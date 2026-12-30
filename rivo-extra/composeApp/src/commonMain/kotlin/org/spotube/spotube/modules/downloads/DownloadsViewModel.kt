/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.modules.library.local.LocalPlaylistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class DownloadRowAction { Cancel, Retry, Remove }

data class DownloadRowUiState(
    val id: String,
    val title: String,
    val artists: String,
    val album: String? = null,
    val artworkUrl: String?,
    val status: DownloadStatus,
    val progress: Float,
    val percent: Int,
    val error: String?,
    val action: DownloadRowAction,
    val localPath: String? = null,
    val durationMs: Long = 0L,
    val canFetchLyrics: Boolean = false,
    val coverBytes: ByteArray? = null,
    val localCoverPath: String? = null,
)

data class DownloadsUiState(
    val items: List<DownloadRowUiState> = emptyList(),
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val canClearCompleted: Boolean = false,
    /** Folder new downloads are saved to, shown so users can find their files. */
    val folder: String = ""
)

internal fun downloadsUiState(items: List<DownloadItem>, folder: String = ""): DownloadsUiState {
    val sorted = items.sortedWith(DownloadItemComparator)
    val completedCount = sorted.count { it.status == DownloadStatus.Completed }
    return DownloadsUiState(
        items = sorted.map { item ->
            val progress = item.progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
            val artwork = (item.track?.album?.thumbnails ?: item.track?.thumbnails)
                ?.firstOrNull()?.url?.takeIf { it.isNotBlank() } ?: item.artworkUrl
            DownloadRowUiState(
                id = item.id,
                title = item.title,
                artists = item.artists,
                album = item.album,
                artworkUrl = artwork,
                status = item.status,
                progress = progress,
                percent = (progress * 100).toInt(),
                error = item.errorMessage ?: (item.status as? DownloadStatus.Failed)?.error,
                action = when (item.status) {
                    DownloadStatus.Completed -> DownloadRowAction.Remove
                    is DownloadStatus.Failed, DownloadStatus.Cancelled -> DownloadRowAction.Retry
                    else -> DownloadRowAction.Cancel
                },
                localPath = item.savedPath,
                durationMs = item.track?.durationMs ?: item.durationMs,
                canFetchLyrics = item.status == DownloadStatus.Completed && item.track != null,
                coverBytes = item.coverBytes?.takeIf { it.isNotEmpty() },
                localCoverPath = item.localCoverPath,
            )
        },
        activeCount = items.count { it.status == DownloadStatus.Downloading || it.status == DownloadStatus.Queued },
        completedCount = completedCount,
        canClearCompleted = items.any { it.status == DownloadStatus.Completed && it.track != null },
        folder = folder
    )
}

class DownloadsViewModel(
    private val downloadManager: DownloadManager,
    private val audioPlayerQueue: AudioPlayerQueue,
    private val localPlaylistRepository: LocalPlaylistRepository,
) : ViewModel() {
    val downloads: StateFlow<List<DownloadItem>> = downloadManager.downloadsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val uiState = combine(downloadManager.downloadsFlow, downloadManager.downloadFolder, ::downloadsUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DownloadsUiState())

    init {
        downloadManager.refreshSavedDownloads()
    }

    fun refresh() {
        downloadManager.refreshSavedDownloads()
    }

    fun play(id: String) {
        val playable = uiState.value.items.filter {
            it.status == DownloadStatus.Completed && !it.localPath.isNullOrBlank()
        }
        val startIndex = playable.indexOfFirst { it.id == id }
        if (startIndex < 0) return
        viewModelScope.launch {
            audioPlayerQueue.load(
                entries = playable.map { row ->
                    QueueEntry.LocalTrack(
                        name = row.title,
                        artists = row.artists.split(',').map(String::trim).filter(String::isNotBlank),
                        duration = row.durationMs,
                        album = row.album,
                        coverBytes = row.coverBytes,
                        url = requireNotNull(row.localPath),
                    )
                },
                autoPlay = true,
                startPosition = startIndex,
                collectionEntry = null,
            )
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackPath: String) {
        viewModelScope.launch {
            localPlaylistRepository.addTracks(playlistId, listOf(trackPath))
        }
    }

    fun createPlaylistWithTrack(name: String, trackPath: String?) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            localPlaylistRepository.create(
                name = trimmed,
                trackPaths = if (!trackPath.isNullOrBlank()) listOf(trackPath) else emptyList()
            )
        }
    }

    fun deleteLocalPlaylist(playlistId: String) {
        viewModelScope.launch {
            localPlaylistRepository.delete(playlistId)
        }
    }

    fun downloadTrack(track: MetadataTrack) {
        downloadManager.enqueue(track)
    }

    fun downloadTracks(tracks: List<MetadataTrack>) {
        tracks.forEach { track ->
            downloadManager.enqueue(track)
        }
    }

    fun cancel(id: String) {
        downloadManager.cancel(id)
    }

    fun retry(id: String) {
        downloadManager.retry(id)
    }

    fun remove(id: String) {
        downloadManager.remove(id)
    }

    fun clearCompleted() {
        downloadManager.clearCompleted()
    }

    fun fetchLyrics(id: String) {
        viewModelScope.launch {
            downloadManager.fetchLyricsForDownload(id)
        }
    }
}
