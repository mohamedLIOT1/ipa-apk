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

package org.spotube.spotube.modules.playlist

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationStrategy
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail
import org.spotube.plugin_interfaces.plugin_apis.metadata.playlist.MetadataPlaylist
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.modules.library.LibraryRepository
import org.spotube.spotube.modules.plugin.PluginManager
import io.github.reactivecircus.cache4k.Cache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistRepository(
    val pluginManager: PluginManager,
    private val libraryRepository: LibraryRepository,
    private val httpClientFactory: HttpClientFactory) {
    val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val plugin
        get() = pluginManager.selectedMetadataPlugin.value

    private val playlistInfoCache = Cache.Builder<String, Pair<MetadataPlaylist, Boolean>>().build()
    private val playlistTracksCache = Cache.Builder<Pair<String, PaginationStrategy>, PaginationResult<MetadataTrack>>().build()
    private val embedFallbackCache = Cache.Builder<String, Pair<MetadataPlaylist, List<MetadataTrack>>>().build()

    init {
        scope.launch {
            pluginManager.selectedMetadataPlugin
                .filterNotNull()
                .flatMapLatest { it.loggedInFlow }
                .distinctUntilChanged()
                .collect { loggedIn ->
                    isLoggedIn = loggedIn
                    invalidateCaches()
                }
        }
    }

    private var isLoggedIn: Boolean = false

    fun invalidateCaches() {
        playlistInfoCache.invalidateAll()
        playlistTracksCache.invalidateAll()
        embedFallbackCache.invalidateAll()
    }

    private fun normalizePlaylistId(rawId: String): String {
        val trimmed = rawId.trim()
        return when {
            trimmed.startsWith("spotify:playlist:") -> trimmed.removePrefix("spotify:playlist:")
            trimmed.contains("open.spotify.com/playlist/") ->
                trimmed.substringAfter("open.spotify.com/playlist/")
                    .substringBefore("?")
                    .substringBefore("/")
            else -> trimmed.substringBefore("?")
        }.trim()
    }

    suspend fun getPlaylistInfo(playlistId: String): Pair<MetadataPlaylist, Boolean>? {
        val cleanId = normalizePlaylistId(playlistId)
        val activePlugin = plugin ?: return fetchSpotifyEmbedPlaylist(cleanId)?.let { (pl, _) -> pl to false }
        return playlistInfoCache.get(cleanId) {
            val pluginPlaylist = runCatching {
                pluginManager.withScope {
                    activePlugin.use {
                        metadataPlaylistAPI.getPlaylist(cleanId)
                    }
                }
            }.getOrNull()
            val playlist = pluginPlaylist
                ?: fetchSpotifyEmbedPlaylist(cleanId)?.first
                ?: throw IllegalStateException("Failed to load playlist $cleanId")
            val isSaved = runCatching {
                pluginManager.withScope {
                    activePlugin.use {
                        libraryRepository.isSavedPlaylists(listOf(cleanId)).firstOrNull() ?: false
                    }
                }
            }.getOrDefault(false)
            playlist to isSaved
        }
    }

    suspend fun getPlaylistTracks(
        playlistId: String,
        paginationStrategy: PaginationStrategy? = null
    ): PaginationResult<MetadataTrack>? {
        val cleanId = normalizePlaylistId(playlistId)
        val strategy = paginationStrategy ?: PaginationStrategy.Offset(0, 20)
        val activePlugin = plugin
        if (activePlugin == null) {
            val tracks = fetchSpotifyEmbedPlaylist(cleanId)?.second ?: return null
            return PaginationResult(items = tracks, totalCount = tracks.size, nextPagination = null)
        }
        return playlistTracksCache.get(cleanId to strategy) {
            val pluginResult = runCatching {
                pluginManager.withScope {
                    activePlugin.use {
                        metadataPlaylistAPI.getPlaylistTracks(
                            id = cleanId,
                            pagination = paginationStrategy
                        )
                    }
                }
            }.getOrNull()
            if (pluginResult != null) return@get pluginResult

            val fallbackTracks = fetchSpotifyEmbedPlaylist(cleanId)?.second
                ?: throw IllegalStateException("Failed to load playlist tracks for $cleanId")
            PaginationResult(
                items = fallbackTracks,
                totalCount = fallbackTracks.size,
                nextPagination = null,
            )
        }
    }

    private suspend fun fetchSpotifyEmbedPlaylist(playlistId: String): Pair<MetadataPlaylist, List<MetadataTrack>>? {
        if (playlistId.isBlank()) return null
        return runCatching {
            embedFallbackCache.get(playlistId) {
                val res = httpClientFactory.default.get("https://open.spotify.com/embed/playlist/$playlistId")
                if (!res.status.isSuccess()) error("HTTP ${res.status.value}")
                val html = res.bodyAsText()
                val marker = "<script id=\"__NEXT_DATA__\" type=\"application/json\">"
                val start = html.indexOf(marker)
                if (start < 0) error("Missing __NEXT_DATA__")
                val jsonStart = start + marker.length
                val jsonEnd = html.indexOf("</script>", jsonStart)
                if (jsonEnd < 0) error("Malformed __NEXT_DATA__")
                val root = json.parseToJsonElement(html.substring(jsonStart, jsonEnd)).jsonObject
                val entity = root["props"]?.jsonObject
                    ?.get("pageProps")?.jsonObject
                    ?.get("state")?.jsonObject
                    ?.get("data")?.jsonObject
                    ?.get("entity")?.jsonObject
                    ?: error("Missing embed entity")

                val title = entity["name"]?.jsonPrimitive?.content
                    ?: entity["title"]?.jsonPrimitive?.content
                    ?: "Spotify Playlist"
                val subtitle = entity["subtitle"]?.jsonPrimitive?.content
                val thumbs = entity["coverArt"]?.jsonObject
                    ?.get("sources")?.jsonArray
                    ?.mapNotNull { src ->
                        val obj = src.jsonObject
                        val url = obj["url"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        Thumbnail(
                            url = url,
                            width = obj["width"]?.jsonPrimitive?.intOrNull ?: 0,
                            height = obj["height"]?.jsonPrimitive?.intOrNull ?: 0,
                        )
                    }.orEmpty()

                val rawTracks = entity["trackList"]?.jsonArray.orEmpty()
                val tracks = rawTracks.mapIndexedNotNull { idx, elem ->
                    val t = elem.jsonObject
                    val uri = t["uri"]?.jsonPrimitive?.content.orEmpty()
                    val trackId = uri.removePrefix("spotify:track:").ifBlank { return@mapIndexedNotNull null }
                    val trackTitle = t["title"]?.jsonPrimitive?.content.orEmpty().ifBlank { "Track" }
                    val artistsText = t["subtitle"]?.jsonPrimitive?.content.orEmpty()
                    val artists = artistsText.split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .mapIndexed { aIdx, aName ->
                            MetadataArtist.Basic(
                                id = "spotify-artist-$trackId-$aIdx",
                                name = aName,
                                thumbnails = emptyList(),
                                externalUri = null,
                            )
                        }
                    MetadataTrack(
                        id = trackId,
                        title = trackTitle,
                        durationMs = t["duration"]?.jsonPrimitive?.longOrNull ?: 0L,
                        trackNumber = idx + 1,
                        discNumber = 1,
                        artists = artists,
                        album = null,
                        thumbnails = thumbs.takeIf { it.isNotEmpty() },
                        explicit = t["isExplicit"]?.jsonPrimitive?.booleanOrNull,
                        popularity = null,
                        isrcCode = null,
                        externalUri = "https://open.spotify.com/track/$trackId",
                    )
                }

                val playlist = MetadataPlaylist(
                    id = playlistId,
                    title = title,
                    description = subtitle,
                    thumbnails = thumbs,
                    trackCount = tracks.size,
                    externalUri = "https://open.spotify.com/playlist/$playlistId",
                    owner = null,
                )
                playlist to tracks
            }
        }.getOrNull()
    }

    suspend fun toggleSavedPlaylist(playlistId: String, currentIsSaved: Boolean) = plugin?.let { plugin ->
        if (currentIsSaved) {
            libraryRepository.removeSavedPlaylists(listOf(playlistId))
        } else {
            libraryRepository.savePlaylists(listOf(playlistId))
        }
        !currentIsSaved
    }
}
