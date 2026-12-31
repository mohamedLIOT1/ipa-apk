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

package org.spotube.spotube.modules.lyrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsLine
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.modules.downloads.DownloadManager
import org.spotube.spotube.modules.downloads.OfflineLyricsStore
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.quran.SurahMetadata
import org.spotube.spotube.modules.quran.detectQuranSurah
import kotlinx.coroutines.flow.MutableStateFlow
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import uniffi.compose_app.readAudioLyrics
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.time.Duration.Companion.milliseconds

@Serializable
enum class LyricType {
    STATIC,
    SYNCED,
    MUSHAF
}

data class LyricsUiState(
    val mode: LyricType = LyricType.SYNCED,
    val syncedLyrics: List<LyricsLine>? = null,
    val plainLyrics: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentIndex: Int = -1,
    val trackTitle: String = "",
    val trackArtists: String = "",
    val coverUrl: String = "",
    val coverBytes: ByteArray? = null,
    val localCoverPath: String? = null,
    val quranSurah: SurahMetadata? = null)

class LyricsViewModel(
    private val pluginManager: PluginManager,
    private val audioPlayer: AudioPlayerInterface,
    private val audioPlayerQueue: AudioPlayerQueue,
    private val offlineLyricsStore: OfflineLyricsStore,
    private val downloadManager: DownloadManager) : ViewModel() {

    private val _uiState = MutableStateFlow(LyricsUiState())

    // Only re-emits when the active line changes, not on every position tick.
    private val currentIndexFlow = combine(
        _uiState.map { it.syncedLyrics }.distinctUntilChanged(),
        audioPlayer.positionFlow
    ) { lyrics, position -> activeLineIndex(lyrics, position.inWholeMilliseconds) }
        .distinctUntilChanged()

    val uiState: StateFlow<LyricsUiState> = combine(_uiState, currentIndexFlow) { state, index ->
        state.copy(currentIndex = index)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsUiState())

    private var currentTrackId: String? = null

    fun setMode(mode: LyricType) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun loadLyrics(forceReload: Boolean = false) {
        viewModelScope.launch {
            val entry = audioPlayerQueue.currentQueueEntryFlow.value ?: return@launch
            if (entry is QueueEntry.LocalTrack) {
                loadOfflineLyrics(entry, forceReload)
                return@launch
            }
            val track = (entry as? QueueEntry.StreamingTrack)?.track ?: return@launch

            if (!forceReload && currentTrackId == track.id &&
                (_uiState.value.syncedLyrics != null || _uiState.value.plainLyrics != null)
            ) {
                return@launch
            }

            currentTrackId = track.id
            val artistStr = track.artists.joinToString(", ") { it.name }
            val localMatch = downloadManager.findLocalDownload(
                trackId = track.id,
                title = track.title,
                artists = track.artists.map { it.name },
            )
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val lyrics = pluginManager.selectedLyricsPlugin.value?.let { pluginService ->
                    pluginService.use { lyricsAPI.getLyrics(track) }
                }
                if (lyrics != null && (!lyrics.syncedLyrics.isNullOrEmpty() || !lyrics.plainLyrics.isNullOrBlank())) {
                    val lrcText = buildLrcText(lyrics.syncedLyrics, lyrics.plainLyrics)
                    if (lrcText.isNotBlank()) {
                        offlineLyricsStore.save(
                            lrcText = lrcText,
                            trackId = track.id,
                            title = track.title,
                            artists = artistStr,
                            savedPath = localMatch?.savedPath,
                        )
                    }
                    _uiState.update {
                        it.copy(
                            syncedLyrics = lyrics.syncedLyrics,
                            plainLyrics = lyrics.plainLyrics,
                            isLoading = false,
                            error = null,
                        )
                    }
                } else {
                    val loaded = loadCachedOrEmbeddedLyrics(
                        trackId = track.id,
                        title = track.title,
                        artists = artistStr,
                        savedPath = localMatch?.savedPath,
                    )
                    if (!loaded) _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                val loaded = loadCachedOrEmbeddedLyrics(
                    trackId = track.id,
                    title = track.title,
                    artists = artistStr,
                    savedPath = localMatch?.savedPath,
                )
                if (!loaded) _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    private suspend fun loadOfflineLyrics(entry: QueueEntry.LocalTrack, forceReload: Boolean) {
        if (!forceReload && currentTrackId == entry.url &&
            (_uiState.value.syncedLyrics != null || _uiState.value.plainLyrics != null)
        ) {
            return
        }
        currentTrackId = entry.url
        val artistStr = entry.artists.joinToString(", ")
        val localMatch = downloadManager.downloadsFlow.value.firstOrNull { it.savedPath == entry.url }
            ?: downloadManager.findLocalDownload("", entry.name, entry.artists)
        val loaded = loadCachedOrEmbeddedLyrics(
            trackId = localMatch?.trackId,
            title = entry.name,
            artists = artistStr,
            savedPath = entry.url,
        )
        if (!loaded) {
            _uiState.update { it.copy(syncedLyrics = null, plainLyrics = null, isLoading = false) }
        }
    }

    private suspend fun loadCachedOrEmbeddedLyrics(
        trackId: String?,
        title: String,
        artists: String,
        savedPath: String?,
    ): Boolean {
        val sidecar = offlineLyricsStore.load(
            trackId = trackId,
            title = title,
            artists = artists,
            savedPath = savedPath,
        )
        val embedded = if (sidecar.isNullOrBlank() && !savedPath.isNullOrBlank()) {
            runCatching { readAudioLyrics(savedPath) }.getOrNull()
        } else null
        val lrcFileText = if (sidecar.isNullOrBlank() && embedded.isNullOrBlank() &&
            !savedPath.isNullOrBlank() && !savedPath.startsWith("content:")
        ) {
            val base = savedPath.substringBeforeLast('.')
            val lrcPath = "$base.lrc".toPath()
            runCatching {
                if (FileSystem.SYSTEM.exists(lrcPath)) FileSystem.SYSTEM.read(lrcPath) { readUtf8() } else null
            }.getOrNull()
        } else null

        val raw = sidecar ?: embedded ?: lrcFileText
        if (raw.isNullOrBlank()) return false
        val synced = parseLrcLines(raw)
        _uiState.update {
            it.copy(
                syncedLyrics = synced.takeIf { lines -> lines.isNotEmpty() },
                plainLyrics = if (synced.isEmpty()) raw else synced.joinToString("\n") { l -> l.text },
                isLoading = false,
                error = null,
            )
        }
        return true
    }

    private fun buildLrcText(synced: List<LyricsLine>?, plain: String?): String = buildString {
        if (!synced.isNullOrEmpty()) {
            synced.forEach { line ->
                val ms = line.time.coerceAtLeast(0L)
                val mins = (ms / 60_000L).toString().padStart(2, '0')
                val secs = ((ms % 60_000L) / 1000L).toString().padStart(2, '0')
                val centis = ((ms % 1000L) / 10L).toString().padStart(2, '0')
                append("[$mins:$secs.$centis]${line.text}\n")
            }
        } else if (!plain.isNullOrBlank()) {
            append(plain)
        }
    }.trim()

    private fun parseLrcLines(raw: String): List<LyricsLine> {
        val regex = Regex("""^\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)$""")
        return raw.lines().mapNotNull { line ->
            val match = regex.matchEntire(line.trim()) ?: return@mapNotNull null
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val msPart = when (fracStr.length) {
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                3 -> fracStr.toLongOrNull() ?: 0L
                else -> 0L
            }
            LyricsLine(time = min * 60_000L + sec * 1000L + msPart, text = match.groupValues[4])
        }
    }

    init {
        viewModelScope.launch {
            audioPlayerQueue.currentQueueEntryFlow.collect { entry ->
                val trackId = when (entry) {
                    is QueueEntry.StreamingTrack -> entry.track.id
                    is QueueEntry.LocalTrack -> entry.url
                    null -> null
                }
                if (entry is QueueEntry.StreamingTrack) {
                    val track = entry.track
                    val artistsText = track.artists.joinToString(", ") { artist -> artist.name }
                    val surah = detectQuranSurah(track.title, artistsText, track.album?.title.orEmpty())
                    val localMatch = downloadManager.findLocalDownload(
                        trackId = track.id,
                        title = track.title,
                        artists = track.artists.map { it.name },
                    )
                    _uiState.update {
                        it.copy(
                            trackTitle = track.title,
                            trackArtists = artistsText,
                            coverUrl = (track.album?.thumbnails ?: track.thumbnails)
                                ?.firstOrNull()?.url.orEmpty(),
                            coverBytes = localMatch?.coverBytes?.takeIf { b -> b.isNotEmpty() },
                            localCoverPath = localMatch?.localCoverPath,
                            quranSurah = surah,
                            mode = if (surah != null) LyricType.MUSHAF else if (it.mode == LyricType.MUSHAF) LyricType.SYNCED else it.mode,
                        )
                    }
                } else if (entry is QueueEntry.LocalTrack) {
                    val artistsText = entry.artists.joinToString(", ")
                    val surah = detectQuranSurah(entry.name, artistsText, entry.album.orEmpty())
                    val localMatch = downloadManager.downloadsFlow.value.firstOrNull { it.savedPath == entry.url }
                        ?: downloadManager.findLocalDownload("", entry.name, entry.artists)
                    _uiState.update {
                        it.copy(
                            trackTitle = entry.name,
                            trackArtists = artistsText,
                            coverUrl = localMatch?.artworkUrl.orEmpty(),
                            coverBytes = entry.coverBytes?.takeIf { b -> b.isNotEmpty() }
                                ?: localMatch?.coverBytes?.takeIf { b -> b.isNotEmpty() },
                            localCoverPath = localMatch?.localCoverPath,
                            quranSurah = surah,
                            mode = if (surah != null) LyricType.MUSHAF else if (it.mode == LyricType.MUSHAF) LyricType.SYNCED else it.mode,
                        )
                    }
                }
                if (trackId != currentTrackId) {
                    loadLyrics()
                }
            }
        }
    }

    fun seekToLine(line: LyricsLine) {
        viewModelScope.launch {
            audioPlayer.seekTo(line.time.milliseconds)
        }
    }

    private fun activeLineIndex(lyrics: List<LyricsLine>?, positionMillis: Long): Int {
        if (lyrics.isNullOrEmpty()) return -1
        val index = lyrics.indexOfLast { it.time <= positionMillis }
        return index.coerceAtLeast(0)
    }
}
