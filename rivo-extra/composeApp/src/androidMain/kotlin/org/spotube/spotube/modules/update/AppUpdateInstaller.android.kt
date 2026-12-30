package org.spotube.spotube.modules.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.GZIPInputStream

private val logger = Logger.withTag("AppUpdateInstaller")
private const val PATCH_MAGIC = "RPATCH1"
private const val OP_COPY = 1
private const val OP_ADD = 2
private const val IO_BUFFER_BYTES = 128 * 1024
private const val PARALLEL_SEGMENTS = 4
private const val MIN_PARALLEL_SIZE_BYTES = 2L * 1024 * 1024
private const val CONNECT_TIMEOUT_MS = 20_000
private const val READ_TIMEOUT_MS = 45_000
private const val MAX_RETRIES = 4
private const val MAX_REDIRECTS = 6
private const val PROGRESS_THROTTLE_MS = 150L
private const val USER_AGENT = "RivoExtra-Updater/1.0"

private data class ResolvedRemote(
    val finalUrl: String,
    val contentLength: Long,
    val supportsRanges: Boolean,
)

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
        val updateDir = File(context.cacheDir, "rivo_update").apply { mkdirs() }
        val updateApk = File(updateDir, "rivo-extra-update.apk")
        val patchFile = File(updateDir, "rivo-extra-update.rpatch")
        runCatching { updateApk.delete() }
        runCatching { patchFile.delete() }

        var patched = false
        if (!patchUrl.isNullOrBlank()) {
            patched = runCatching {
                downloadFastWithResume(patchUrl, patchFile, onProgress)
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
            downloadFastWithResume(apkUrl, updateApk, onProgress)
        }

        cleanupSegmentFiles(updateDir, updateApk.name)
        cleanupSegmentFiles(updateDir, patchFile.name)

        withContext(Dispatchers.Main) {
            launchPackageInstaller(context, updateApk)
        }
    }
}

private fun resolveRemote(urlString: String): ResolvedRemote {
    var currentUrl = urlString
    repeat(MAX_REDIRECTS) {
        val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "HEAD"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept-Encoding", "identity")
        }
        try {
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                if (!location.isNullOrBlank()) {
                    currentUrl = URL(URL(currentUrl), location).toString()
                    return@repeat
                }
            }
            if (code in 200..299) {
                val length = conn.contentLengthLong
                val ranges = conn.getHeaderField("Accept-Ranges")
                    ?.equals("bytes", ignoreCase = true) == true
                return ResolvedRemote(currentUrl, length, ranges)
            }
            // Some servers reject HEAD (403/405); fall back to single-connection GET
            return ResolvedRemote(currentUrl, -1L, false)
        } finally {
            conn.disconnect()
        }
    }
    return ResolvedRemote(currentUrl, -1L, false)
}

private suspend fun downloadFastWithResume(
    url: String,
    destination: File,
    onProgress: (Float?) -> Unit,
) {
    onProgress(0f)
    val resolved = runCatching { resolveRemote(url) }.getOrElse {
        ResolvedRemote(url, -1L, false)
    }
    logger.i {
        "Downloading update from ${resolved.finalUrl} size=${resolved.contentLength} ranges=${resolved.supportsRanges}"
    }

    val parent = destination.parentFile ?: error("Missing parent directory for update file")
    cleanupSegmentFiles(parent, destination.name)

    if (resolved.supportsRanges && resolved.contentLength >= MIN_PARALLEL_SIZE_BYTES) {
        val ok = runCatching {
            downloadParallel(resolved.finalUrl, resolved.contentLength, destination, onProgress)
            true
        }.onFailure { err ->
            logger.w(err) { "Parallel update download failed; retrying single-stream with resume" }
            cleanupSegmentFiles(parent, destination.name)
        }.getOrDefault(false)
        if (ok) return
    }

    downloadSingleWithResume(resolved.finalUrl, resolved.contentLength, destination, onProgress)
}

private suspend fun downloadParallel(
    url: String,
    totalSize: Long,
    destination: File,
    onProgress: (Float?) -> Unit,
) {
    val parent = destination.parentFile!!
    val segmentSize = totalSize / PARALLEL_SEGMENTS
    val downloadedTotal = AtomicLong(0L)
    val lastEmitMs = AtomicLong(0L)
    val lastPercent = AtomicLong(-1L)

    fun reportProgress(force: Boolean = false) {
        val now = System.currentTimeMillis()
        val current = downloadedTotal.get()
        val pct = ((current * 100L) / totalSize).coerceIn(0L, 100L)
        if (!force && pct == lastPercent.get() && now - lastEmitMs.get() < PROGRESS_THROTTLE_MS) {
            return
        }
        lastPercent.set(pct)
        lastEmitMs.set(now)
        onProgress((current.toFloat() / totalSize.toFloat()).coerceIn(0f, 1f))
    }

    val segmentFiles = (0 until PARALLEL_SEGMENTS).map { i ->
        File(parent, "${destination.name}.part$i")
    }

    try {
        coroutineScope {
            segmentFiles.mapIndexed { i, partFile ->
                val start = i * segmentSize
                val end = if (i == PARALLEL_SEGMENTS - 1) totalSize - 1 else (i + 1) * segmentSize - 1
                async(Dispatchers.IO) {
                    downloadSegmentWithRetry(url, partFile, start, end, downloadedTotal, ::reportProgress)
                }
            }.awaitAll()
        }

        val buffer = ByteArray(IO_BUFFER_BYTES)
        BufferedOutputStream(FileOutputStream(destination), IO_BUFFER_BYTES).use { out ->
            for (partFile in segmentFiles) {
                BufferedInputStream(FileInputStream(partFile), IO_BUFFER_BYTES).use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                    }
                }
            }
            out.flush()
        }

        if (destination.length() != totalSize) {
            error("Update size mismatch: expected $totalSize bytes, got ${destination.length()}")
        }
        reportProgress(force = true)
    } finally {
        segmentFiles.forEach { runCatching { it.delete() } }
    }
}

private suspend fun downloadSegmentWithRetry(
    url: String,
    partFile: File,
    start: Long,
    end: Long,
    downloadedTotal: AtomicLong,
    onTick: () -> Unit,
) {
    val expectedLength = end - start + 1
    var lastError: Throwable? = null

    repeat(MAX_RETRIES) { attempt ->
        val alreadyHave = if (partFile.exists()) partFile.length().coerceIn(0L, expectedLength) else 0L
        if (alreadyHave == expectedLength) return

        val rangeStart = start + alreadyHave
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Range", "bytes=$rangeStart-$end")
            }
            try {
                val code = conn.responseCode
                if (code != HttpURLConnection.HTTP_PARTIAL) {
                    error("Expected HTTP 206 for range $rangeStart-$end, got HTTP $code")
                }
                val buffer = ByteArray(IO_BUFFER_BYTES)
                conn.inputStream.buffered(IO_BUFFER_BYTES).use { input ->
                    FileOutputStream(partFile, alreadyHave > 0L).buffered(IO_BUFFER_BYTES).use { out ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            out.write(buffer, 0, read)
                            downloadedTotal.addAndGet(read.toLong())
                            onTick()
                        }
                        out.flush()
                    }
                }
                if (partFile.length() == expectedLength) return
                error("Segment incomplete: ${partFile.length()} / $expectedLength")
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            lastError = e
            logger.w(e) { "Segment $start-$end attempt ${attempt + 1} failed" }
            if (attempt < MAX_RETRIES - 1) delay(800L * (attempt + 1))
        }
    }
    throw lastError ?: error("Segment $start-$end failed")
}

private suspend fun downloadSingleWithResume(
    url: String,
    knownTotal: Long,
    destination: File,
    onProgress: (Float?) -> Unit,
) {
    var totalSize = knownTotal
    var lastError: Throwable? = null
    var lastEmitMs = 0L
    var lastPercent = -1

    repeat(MAX_RETRIES) { attempt ->
        val alreadyHave = if (destination.exists()) destination.length() else 0L
        if (totalSize > 0L && alreadyHave == totalSize) return

        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept-Encoding", "identity")
                if (alreadyHave > 0L) {
                    setRequestProperty("Range", "bytes=$alreadyHave-")
                }
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Download failed with HTTP $code")
                }
                val append = alreadyHave > 0L && code == HttpURLConnection.HTTP_PARTIAL
                val startBytes = if (append) alreadyHave else 0L
                val respLen = conn.contentLengthLong
                if (respLen > 0L) {
                    totalSize = if (append) startBytes + respLen else respLen
                }

                var downloaded = startBytes
                val buffer = ByteArray(IO_BUFFER_BYTES)
                conn.inputStream.buffered(IO_BUFFER_BYTES).use { input ->
                    FileOutputStream(destination, append).buffered(IO_BUFFER_BYTES).use { out ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            out.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (totalSize > 0L) {
                                val pct = ((downloaded * 100L) / totalSize).toInt().coerceIn(0, 100)
                                if (pct != lastPercent || now - lastEmitMs >= PROGRESS_THROTTLE_MS) {
                                    lastPercent = pct
                                    lastEmitMs = now
                                    onProgress((downloaded.toFloat() / totalSize.toFloat()).coerceIn(0f, 1f))
                                }
                            } else if (now - lastEmitMs >= PROGRESS_THROTTLE_MS) {
                                lastEmitMs = now
                                onProgress(null)
                            }
                        }
                        out.flush()
                    }
                }
                if (totalSize > 0L && destination.length() != totalSize) {
                    error("Download incomplete: ${destination.length()} / $totalSize bytes")
                }
                onProgress(1f)
                return
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            lastError = e
            logger.w(e) { "Single-stream update attempt ${attempt + 1} failed" }
            if (attempt < MAX_RETRIES - 1) delay(1_000L * (attempt + 1))
        }
    }
    throw lastError ?: error("Failed to download update")
}

private fun cleanupSegmentFiles(dir: File, baseName: String) {
    runCatching {
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith("$baseName.part")) file.delete()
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
        DataInputStream(GZIPInputStream(BufferedInputStream(FileInputStream(patchFile), IO_BUFFER_BYTES), IO_BUFFER_BYTES)).use { input ->
            val magicBytes = ByteArray(PATCH_MAGIC.length)
            input.readFully(magicBytes)
            val magic = magicBytes.decodeToString()
            require(magic == PATCH_MAGIC) { "Invalid patch header: $magic" }

            val targetSize = input.readLong()
            require(targetSize > 0L) { "Invalid target APK size: $targetSize" }

            val buffer = ByteArray(IO_BUFFER_BYTES)
            BufferedOutputStream(FileOutputStream(targetApk), IO_BUFFER_BYTES).use { out ->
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
