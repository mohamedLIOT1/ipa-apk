package org.spotube.spotube.core.rivo

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.modules.settings.SettingsRepository

@Serializable
data class RivoTrackDto(
    @SerialName("_id") val mongoId: String = "",
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val cover: String = "",
    val coverUrl: String = "",
    val audioUrl: String = "",
    val streamUrl: String = "",
    val youtubeId: String = "",
    val duration: Double = 0.0,
    val plays: Long = 0L,
    val isQuran: Boolean = false,
) {
    val resolvedId: String get() = mongoId.ifBlank { id }
    val resolvedCover: String get() = resolveRivoMediaUrl(coverUrl.ifBlank { cover })
    val resolvedStreamUrl: String
        get() {
            val direct = streamUrl.ifBlank { audioUrl }.trim()
            return when {
                direct.startsWith("http://") || direct.startsWith("https://") -> direct
                direct.startsWith("/") -> "$RIVO_ORIGIN$direct"
                resolvedId.isNotBlank() -> "$RIVO_API_BASE/tracks/$resolvedId/stream"
                else -> ""
            }
        }
}

@Serializable
data class RivoPlaylistDetailDto(
    val id: String = "",
    val name: String = "",
    val cover: String = "",
    val ownerName: String = "",
    val ownerAvatar: String = "",
    val isPublic: Boolean = true,
    val isLikedSongs: Boolean = false,
    val isAlbum: Boolean = false,
    val tracks: List<RivoTrackDto> = emptyList(),
) {
    val resolvedCover: String get() = resolveRivoMediaUrl(cover)
}

@Serializable
data class RivoPlaylistDetailResponse(
    val success: Boolean = false,
    val playlist: RivoPlaylistDetailDto? = null,
    val tracks: List<RivoTrackDto> = emptyList(),
    val error: String? = null,
)

@Serializable
data class RivoAlbumSummaryDto(
    @SerialName("_id") val mongoId: String = "",
    val id: String = "",
    val name: String = "",
    val title: String = "",
    val artist: String = "",
    val cover: String = "",
    val trackCount: Int = 0,
) {
    val resolvedTitle: String get() = name.ifBlank { title }
    val resolvedCover: String get() = resolveRivoMediaUrl(cover)
}

@Serializable
data class RivoArtistDetailDto(
    val id: String = "",
    val name: String = "",
    val bio: String = "",
    val avatar: String = "",
    val cover: String = "",
    val image: String = "",
    val isVerified: Boolean = false,
    val trackCount: Int = 0,
    val totalPlays: Long = 0L,
    val tracks: List<RivoTrackDto> = emptyList(),
    val topTracks: List<RivoTrackDto> = emptyList(),
    val albums: List<RivoAlbumSummaryDto> = emptyList(),
) {
    val resolvedAvatar: String get() = resolveRivoMediaUrl(avatar.ifBlank { cover.ifBlank { image } })
}

@Serializable
data class RivoArtistDetailResponse(
    val success: Boolean = false,
    val artist: RivoArtistDetailDto? = null,
    val error: String? = null,
)

@Serializable
data class RivoAdminAnalyticsData(
    val totalUsers: Int = 0,
    val newUsersWeek: Int = 0,
    val newUsersMonth: Int = 0,
    val totalTracks: Int = 0,
    val onlineNow: Int = 0,
)

@Serializable
data class RivoAdminAnalyticsResponse(
    val success: Boolean = false,
    val data: RivoAdminAnalyticsData? = null,
    val error: String? = null,
)

@Serializable
data class RivoAdminUsersResponse(
    val success: Boolean = false,
    val users: List<RivoUserDto> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class RivoAdminTracksResponse(
    val success: Boolean = false,
    val tracks: List<RivoTrackDto> = emptyList(),
    val total: Int = 0,
)

class RivoCatalogService(
    private val httpClientFactory: HttpClientFactory,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun fetchPlaylistDetails(playlistId: String): RivoPlaylistDetailDto? {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        return runCatching {
            val encoded = playlistId.encodeURLPathPart()
            val res = httpClientFactory.json.get("$RIVO_API_BASE/playlists/$encoded") {
                if (token.isNotBlank()) header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoPlaylistDetailResponse>(res.body())
                val pl = parsed.playlist
                when {
                    pl != null && pl.tracks.isEmpty() && parsed.tracks.isNotEmpty() -> pl.copy(tracks = parsed.tracks)
                    pl != null -> pl
                    parsed.tracks.isNotEmpty() -> RivoPlaylistDetailDto(id = playlistId, name = "Playlist", tracks = parsed.tracks)
                    else -> null
                }
            } else null
        }.getOrNull()
    }

    suspend fun fetchArtistProfile(artistName: String): RivoArtistDetailDto? {
        return runCatching {
            val encoded = artistName.trim().encodeURLPathPart()
            val res = httpClientFactory.json.get("$RIVO_API_BASE/artists/$encoded")
            if (res.status.isSuccess()) {
                json.decodeFromString<RivoArtistDetailResponse>(res.body()).artist
            } else null
        }.getOrNull()
    }

    suspend fun fetchAdminAnalytics(): RivoAdminAnalyticsData? {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return null
        return runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/admin/analytics") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                json.decodeFromString<RivoAdminAnalyticsResponse>(res.body()).data
            } else null
        }.getOrNull()
    }

    suspend fun fetchAdminUsers(): List<RivoUserDto> {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return emptyList()
        return runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/admin/users") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                json.decodeFromString<RivoAdminUsersResponse>(res.body()).users
            } else emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAdminTracks(query: String = ""): List<RivoTrackDto> {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return emptyList()
        return runCatching {
            val encodedQ = query.trim().encodeURLPathPart()
            val url = if (query.isBlank()) "$RIVO_API_BASE/admin/tracks?limit=60"
            else "$RIVO_API_BASE/admin/tracks?limit=60&q=$encodedQ"
            val res = httpClientFactory.json.get(url) {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                json.decodeFromString<RivoAdminTracksResponse>(res.body()).tracks
            } else emptyList()
        }.getOrDefault(emptyList())
    }
}
