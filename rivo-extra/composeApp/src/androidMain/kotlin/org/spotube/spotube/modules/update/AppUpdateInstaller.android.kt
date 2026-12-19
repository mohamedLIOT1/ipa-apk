package org.spotube.spotube.modules.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.spotube.spotube.core.paths.Paths
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.zip.GZIPInputStream

private val logger = Logger.withTag("AppUpdateInstaller")
private const val PATCH_MAGIC = "RPATCH1"
private const val OP_COPY = 1
private const val OP_ADD = 2
private const val IO_CHUNK_BYTES = 64 * 1024

actual suspend fun installAppUpdate(
    apkUrl: String,
    patchUrl: String?,
    httpClient: HttpClient,
    onProgress: (Float?) -> Unit,
    onOpenBrowser: (String) -> Unit,
) {
    val context = Paths.getAppContext()
    if (context == null) {
        onOpenBrowser(apkUrl)
        return
    }

    withContext(Dispatchers.IO) {
        val updateApk = File(context.cacheDir, "rivo-extra-update.apk")
        val patchFile = File(context.cacheDir, "rivo-extra-update.rpatch")
        runCatching { updateApk.delete() }
        runCatching { patchFile.delete() }

        var patched = false
        if (!patchUrl.isNullOrBlank()) {
            patched = runCatching {
                downloadToFile(httpClient, patchUrl, patchFile, onProgress)
                onProgress(null)
                applyBinaryPatch(
                    baseApk = File(context.applicationInfo.sourceDir),
                    patchFile = patchFile,
                    targetApk = updateApk,
                )
                true
            }.onFailure { err ->
                logger.w(err) { "Binary patch failed; falling back to full APK download" }
                runCatching { updateApk.delete() }
            }.getOrDefault(false)
            runCatching { patchFile.delete() }
        }

        if (!patched) {
            downloadToFile(httpClient, apkUrl, updateApk, onProgress)
        }

        withContext(Dispatchers.Main) {
            launchPackageInstaller(context, updateApk)
        }
    }
}

private suspend fun downloadToFile(
    httpClient: HttpClient,
    url: String,
    destination: File,
    onProgress: (Float?) -> Unit,
) {
    onProgress(0f)
    httpClient.prepareGet(url).execute { response ->
        if (!response.status.isSuccess()) {
            error("Download failed with HTTP ${response.status.value}")
        }
        val total = response.contentLength() ?: -1L
        val channel = response.bodyAsChannel()
        val buffer = ByteArray(IO_CHUNK_BYTES)
        var downloaded = 0L

        FileOutputStream(destination).buffered(IO_CHUNK_BYTES).use { out ->
            while (!channel.isClosedForRead) {
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read <= 0) break
                out.write(buffer, 0, read)
                downloaded += read
                if (total > 0L) {
                    onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                } else {
                    onProgress(null)
                }
            }
            out.flush()
        }
    }
}

private fun applyBinaryPatch(
    baseApk: File,
    patchFile: File,
    targetApk: File,
) {
    require(baseApk.exists() && baseApk.length() > 0L) { "Installed base APK is unreadable" }
    RandomAccessFile(baseApk, "r").use { oldRaf ->
        DataInputStream(GZIPInputStream(BufferedInputStream(FileInputStream(patchFile), IO_CHUNK_BYTES))).use { input ->
            val magicBytes = ByteArray(PATCH_MAGIC.length)
            input.readFully(magicBytes)
            val magic = magicBytes.decodeToString()
            require(magic == PATCH_MAGIC) { "Invalid patch header: $magic" }

            val targetSize = input.readLong()
            require(targetSize > 0L) { "Invalid target APK size: $targetSize" }

            val buffer = ByteArray(IO_CHUNK_BYTES)
            BufferedOutputStream(FileOutputStream(targetApk), IO_CHUNK_BYTES).use { out ->
                while (true) {
                    val op = try {
                        input.readUnsignedByte()
                    } catch (_: EOFException) {
                        break
                    }
                    when (op) {
                        OP_COPY -> {
                            val offset = input.readLong()
                            val length = input.readInt()
                            require(offset >= 0L && length >= 0) { "Invalid COPY op: $offset/$length" }
                            oldRaf.seek(offset)
                            var remaining = length
                            while (remaining > 0) {
                                val chunk = minOf(remaining, buffer.size)
                                oldRaf.readFully(buffer, 0, chunk)
                                out.write(buffer, 0, chunk)
                                remaining -= chunk
                            }
                        }
                        OP_ADD -> {
                            val length = input.readInt()
                            require(length >= 0) { "Invalid ADD op: $length" }
                            var remaining = length
                            while (remaining > 0) {
                                val chunk = minOf(remaining, buffer.size)
                                input.readFully(buffer, 0, chunk)
                                out.write(buffer, 0, chunk)
                                remaining -= chunk
                            }
                        }
                        else -> error("Unknown patch opcode: $op")
                    }
                }
                out.flush()
            }
            require(targetApk.length() == targetSize) {
                "Patched APK size mismatch: expected $targetSize, got ${targetApk.length()}"
            }
        }
    }
}

private fun launchPackageInstaller(context: Context, apkFile: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(intent)
}
