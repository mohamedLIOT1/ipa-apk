/* Copyright (C) 2026 Rivo Extra Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.downloads

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.modules.settings.AutoDownloadMode
import org.spotube.spotube.modules.settings.SettingsRepository

/**
 * Automatically enqueues the currently streaming track for offline download once the user
 * listens past the configured threshold (70% or full song completion).
 */
class AutoDownloadService(
    private val settingsRepository: SettingsRepository,
    private val audioPlayer: AudioPlayerInterface,
    private val audioPlayerQueue: AudioPlayerQueue,
    private val downloadManager: DownloadManager,
) {
    private val logger = Logger.withTag("AutoDownloadService")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val triggeredTrackIds = mutableSetOf<String>()

    init {
        scope.launch {
            combine(
                settingsRepository.userSettings,
                audioPlayer.positionFlow,
                audioPlayer.durationFlow,
                audioPlayerQueue.currentQueueEntryFlow,
            ) { settings, position, duration, entry ->
                Quad(settings.autoDownloadOnListen, position.inWholeMilliseconds, duration.inWholeMilliseconds, entry)
            }.collect { (mode, positionMs, durationMs, entry) ->
                if (mode == AutoDownloadMode.OFF || durationMs < MIN_TRACK_DURATION_MS) return@collect
                val streaming = entry as? QueueEntry.StreamingTrack ?: return@collect
                val shouldTrigger = when (mode) {
                    AutoDownloadMode.OFF -> false
                    AutoDownloadMode.AT_70_PERCENT -> positionMs >= (durationMs * 0.70).toLong()
                    AutoDownloadMode.ON_COMPLETE -> positionMs >= durationMs - COMPLETE_TOLERANCE_MS
                }
                if (shouldTrigger) {
                    maybeAutoDownload(streaming.track)
                }
            }
        }

        scope.launch {
            audioPlayer.completionFlow.collect {
                val mode = settingsRepository.userSettings.value.autoDownloadOnListen
                if (mode == AutoDownloadMode.OFF) return@collect
                val streaming = audioPlayerQueue.currentQueueEntryFlow.value as? QueueEntry.StreamingTrack
                    ?: return@collect
                maybeAutoDownload(streaming.track)
            }
        }
    }

    private fun maybeAutoDownload(track: MetadataTrack) {
        val id = track.id
        if (id.isBlank() || id in triggeredTrackIds) return

        val alreadyLocal = downloadManager.findLocalDownload(
            trackId = id,
            title = track.title,
            artists = track.artists.map { it.name },
        ) != null
        if (alreadyLocal) {
            triggeredTrackIds += id
            return
        }

        val alreadyQueued = downloadManager.downloadsFlow.value.any { item ->
            (item.trackId == id || item.track?.id == id) &&
                (item.status is DownloadStatus.Queued || item.status is DownloadStatus.Downloading || item.status is DownloadStatus.Completed)
        }
        if (alreadyQueued) {
            triggeredTrackIds += id
            return
        }

        triggeredTrackIds += id
        logger.i { "Auto-downloading '${track.title}' (threshold reached)" }
        downloadManager.enqueue(track)
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        private const val MIN_TRACK_DURATION_MS = 15_000L
        private const val COMPLETE_TOLERANCE_MS = 2_000L
    }
}
