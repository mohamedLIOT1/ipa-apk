/* Copyright (C) 2026 Rivo Extra Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.downloads

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.modules.library.local_tracks.media.LocalMediaFolder
import org.spotube.spotube.modules.library.local_tracks.media.playableMusicExtensions

@Serializable
internal data class PersistedDownloadEntry(
    val id: String,
    val title: String,
    val artists: String,
    val album: String? = null,
    val savedPath: String,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val completedAtMs: Long = 0L,
)

internal class DownloadHistoryStore(
    private val paths: Paths,
) {
    private val fileSystem = FileSystem.SYSTEM
    private val writeMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun manifestPath() =
        "${paths.getApplicationDataDirPath()}/rivo_downloads_history.json".toPath()

    suspend fun loadPersisted(): List<PersistedDownloadEntry> = withContext(Dispatchers.IO) {
        val path = manifestPath()
        if (!fileSystem.exists(path)) return@withContext emptyList()
        runCatching {
            val raw = fileSystem.read(path) { readUtf8() }
            val entries = json.decodeFromString<List<PersistedDownloadEntry>>(raw)
            entries.filter { entry ->
                entry.savedPath.isNotBlank() && (
                    entry.savedPath.startsWith("content:") ||
                        fileSystem.exists(entry.savedPath.toPath())
                    )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun savePersisted(entries: List<PersistedDownloadEntry>) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            runCatching {
                val target = manifestPath()
                target.parent?.let { fileSystem.createDirectories(it) }
                val tmp = "${target}.tmp".toPath()
                fileSystem.write(tmp) { writeUtf8(json.encodeToString(entries)) }
                runCatching { fileSystem.atomicMove(tmp, target) }
                    .onFailure {
                        fileSystem.write(target) { writeUtf8(json.encodeToString(entries)) }
                        runCatching { fileSystem.delete(tmp) }
                    }
            }
        }
    }

    suspend fun scanSavedDownloads(
        activeDownloadFolder: String,
        indexedFolders: List<LocalMediaFolder>,
        knownEntries: List<PersistedDownloadEntry>,
    ): List<DownloadItem> = withContext(Dispatchers.IO) {
        val byPath = linkedMapOf<String, DownloadItem>()
        val knownNames = hashSetOf<String>()

        knownEntries
            .sortedByDescending { it.completedAtMs }
            .forEach { entry ->
                val exists = entry.savedPath.startsWith("content:") ||
                    runCatching { fileSystem.exists(entry.savedPath.toPath()) }.getOrDefault(false)
                if (!exists) return@forEach
                val item = DownloadItem(
                    id = entry.id,
                    title = entry.title,
                    artists = entry.artists,
                    album = entry.album,
                    status = DownloadStatus.Completed,
                    progress = 1f,
                    savedPath = entry.savedPath,
                    artworkUrl = entry.artworkUrl,
                    durationMs = entry.durationMs,
                )
                byPath[entry.savedPath] = item
                knownNames += entry.savedPath.substringAfterLast('/').substringAfterLast('\\').lowercase()
            }

        val candidateDirs = (
            listOf(
                activeDownloadFolder,
                paths.getUserDownloadsDirPath(),
                "${paths.getApplicationDataDirPath()}/downloads",
                "${paths.getApplicationDataDirPath()}/Rivo Extra",
                "${paths.getApplicationDataDirPath()}/Spotube",
                "${paths.getApplicationCacheDirPath()}/downloads",
            ) + legacyDownloadFolderPaths()
            )
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("content:") }
            .distinct()

        for (dirStr in candidateDirs) {
            val dir = runCatching { dirStr.toPath() }.getOrNull() ?: continue
            val files = runCatching {
                if (fileSystem.exists(dir)) fileSystem.list(dir) else emptyList()
            }.getOrDefault(emptyList())

            for (file in files) {
                val name = file.name
                if (name.startsWith('.')) continue
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext !in playableMusicExtensions) continue
                val fullPath = file.toString()
                if (fullPath in byPath || name.lowercase() in knownNames) continue

                val meta = runCatching { fileSystem.metadataOrNull(file) }.getOrNull()
                if (meta == null || meta.isDirectory || (meta.size ?: 0L) <= 0L) continue

                val (artist, title) = parseArtistAndTitle(name)
                byPath[fullPath] = DownloadItem(
                    id = "disk_${fullPath.hashCode()}",
                    title = title,
                    artists = artist,
                    album = null,
                    status = DownloadStatus.Completed,
                    progress = 1f,
                    totalBytes = meta.size ?: 0L,
                    downloadedBytes = meta.size ?: 0L,
                    savedPath = fullPath,
                )
                knownNames += name.lowercase()
            }
        }

        // Also surface downloads indexed via Android MediaStore / SAF inside known download folders
        val normalizedActive = activeDownloadFolder.trimEnd('/').lowercase()
        for (folder in indexedFolders) {
            val folderLower = folder.path.lowercase()
            val nameLower = folder.name.lowercase()
            val isDownloadFolder =
                (normalizedActive.isNotBlank() && folderLower == normalizedActive) ||
                    nameLower in DOWNLOAD_FOLDER_NAMES ||
                    folderLower.contains("/rivo extra") ||
                    folderLower.contains("/rivoextra") ||
                    folderLower.contains("/spotube") ||
                    folderLower.endsWith("/downloads")
            if (!isDownloadFolder) continue

            for (track in folder.tracks) {
                val path = track.path
                if (path in byPath) continue
                val browserName = (track.browserPath ?: path)
                    .substringAfterLast('/').substringAfterLast('\\').lowercase()
                if (track.browserPath != null && track.browserPath in byPath) continue
                if (browserName.isNotBlank() && browserName in knownNames) continue
                // Skip filesystem paths that were deleted since last index
                if (!path.startsWith("content:") &&
                    !runCatching { fileSystem.exists(path.toPath()) }.getOrDefault(false)
                ) continue

                byPath[path] = DownloadItem(
                    id = "indexed_${path.hashCode()}",
                    title = track.name.ifBlank { parseArtistAndTitle(browserName).second },
                    artists = track.artists.joinToString(", "),
                    album = track.album,
                    status = DownloadStatus.Completed,
                    progress = 1f,
                    savedPath = path,
                    durationMs = track.durationMs,
                )
                if (browserName.isNotBlank()) knownNames += browserName
            }
        }

        byPath.values.toList()
    }

    private fun parseArtistAndTitle(filename: String): Pair<String, String> {
        val stem = filename.substringBeforeLast('.')
        val splitIndex = stem.indexOf(" - ")
        return if (splitIndex > 0 && splitIndex + 3 < stem.length) {
            stem.substring(0, splitIndex).trim() to stem.substring(splitIndex + 3).trim()
        } else {
            "" to stem.trim()
        }
    }

    companion object {
        private val DOWNLOAD_FOLDER_NAMES = setOf("rivo extra", "rivoextra", "spotube", "downloads")
    }
}
