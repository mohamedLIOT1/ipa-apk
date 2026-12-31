/* Copyright (C) 2026 Rivo Extra Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.downloads

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.spotube.spotube.core.paths.Paths

/**
 * App-internal sidecar cache for downloaded/viewed lyrics so offline playback
 * always finds lyrics even when container tagging fails or files live under Android content:// URIs.
 */
class OfflineLyricsStore(
    private val paths: Paths,
) {
    private val fileSystem = FileSystem.SYSTEM
    private val writeMutex = Mutex()

    private fun lyricsDir(): Path =
        "${paths.getApplicationDataDirPath()}/download_lyrics".toPath()

    private fun keyFile(prefix: String, key: String): Path {
        val hash = key.hashCode().toUInt().toString(16)
        return lyricsDir() / "${prefix}_${hash}.lrc".toPath()
    }

    private fun normalize(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9\\u0600-\\u06FF]+"), " ").trim()

    suspend fun save(
        lrcText: String,
        trackId: String? = null,
        title: String? = null,
        artists: String? = null,
        savedPath: String? = null,
    ) = withContext(Dispatchers.IO) {
        val clean = lrcText.trim()
        if (clean.isBlank()) return@withContext
        val targets = buildList {
            trackId?.trim()?.takeIf { it.isNotBlank() }?.let { add(keyFile("id", it)) }
            savedPath?.trim()?.takeIf { it.isNotBlank() }?.let { add(keyFile("path", it)) }
            val normTitle = title?.let(::normalize).orEmpty()
            val normArtist = artists?.substringBefore(',')?.let(::normalize).orEmpty()
            if (normTitle.isNotBlank()) {
                add(keyFile("meta", "$normArtist|$normTitle"))
                add(keyFile("title", normTitle))
            }
        }.distinct()
        if (targets.isEmpty()) return@withContext
        writeMutex.withLock {
            runCatching {
                val dir = lyricsDir()
                fileSystem.createDirectories(dir)
                targets.forEach { target ->
                    runCatching { fileSystem.write(target) { writeUtf8(clean) } }
                }
            }
        }
    }

    suspend fun load(
        trackId: String? = null,
        title: String? = null,
        artists: String? = null,
        savedPath: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        val candidates = buildList {
            trackId?.trim()?.takeIf { it.isNotBlank() }?.let { add(keyFile("id", it)) }
            savedPath?.trim()?.takeIf { it.isNotBlank() }?.let { add(keyFile("path", it)) }
            val normTitle = title?.let(::normalize).orEmpty()
            val normArtist = artists?.substringBefore(',')?.let(::normalize).orEmpty()
            if (normTitle.isNotBlank() && normArtist.isNotBlank()) {
                add(keyFile("meta", "$normArtist|$normTitle"))
            }
            if (normTitle.isNotBlank()) {
                add(keyFile("title", normTitle))
            }
        }.distinct()
        for (file in candidates) {
            val content = runCatching {
                if (fileSystem.exists(file)) fileSystem.read(file) { readUtf8() }.takeIf { it.isNotBlank() }
                else null
            }.getOrNull()
            if (!content.isNullOrBlank()) return@withContext content
        }
        null
    }

    suspend fun deleteFor(savedPath: String?) = withContext(Dispatchers.IO) {
        val p = savedPath?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext
        runCatching {
            val file = keyFile("path", p)
            if (fileSystem.exists(file)) fileSystem.delete(file)
        }
    }
}
