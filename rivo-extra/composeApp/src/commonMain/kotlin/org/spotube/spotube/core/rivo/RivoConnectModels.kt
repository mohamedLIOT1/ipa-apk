package org.spotube.spotube.core.rivo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val RIVO_ORIGIN = "https://rivo-m.duckdns.org"
const val RIVO_API_BASE = "$RIVO_ORIGIN/api"

fun resolveRivoMediaUrl(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    return when {
        clean.startsWith("http://") || clean.startsWith("https://") || clean.startsWith("data:") -> clean
        clean.startsWith("/") -> "$RIVO_ORIGIN$clean"
        else -> "$RIVO_ORIGIN/$clean"
    }
}

@Serializable
data class RivoLoginRequest(
    val identifier: String,
    val password: String,
)

@Serializable
data class RivoRegisterRequest(
    val name: String,
    val email: String,
    val password: String,
)

@Serializable
data class RivoUpdateProfileRequest(
    val name: String? = null,
    val bio: String? = null,
)

@Serializable
data class RivoPlaylistDto(
    val id: String = "",
    val name: String = "",
    val cover: String = "",
    val trackIds: List<String> = emptyList(),
    val isLikedSongs: Boolean = false,
    val isPublic: Boolean = true,
    val description: String = "",
    val isQuran: Boolean = false,
) {
    val resolvedCover: String get() = resolveRivoMediaUrl(cover)
}

@Serializable
data class RivoTopTrackDto(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val cover: String = "",
    val plays: Int = 0,
    val seconds: Long = 0L,
)

@Serializable
data class RivoUserDto(
    @SerialName("_id") val mongoId: String = "",
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val avatar: String = "",
    val bio: String = "",
    val role: String = "",
    val isAdmin: Boolean = false,
    val isVerified: Boolean = false,
    val isBot: Boolean = false,
    val isArtist: Boolean = false,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val playlistsCount: Int = 0,
    val likedSongsCount: Int = 0,
    val likedTrackIds: List<String> = emptyList(),
    val followedArtists: List<String> = emptyList(),
    val playlists: List<RivoPlaylistDto> = emptyList(),
    val totalListeningSeconds: Long = 0L,
    val weeklyListeningSeconds: Long = 0L,
    val weeklyWeek: String = "",
    val topTrack: RivoTopTrackDto? = null,
    val unreadCount: Int = 0,
    val isFollowing: Boolean = false,
) {
    val resolvedId: String get() = id.ifBlank { mongoId }
    val resolvedAvatar: String get() = resolveRivoMediaUrl(avatar)
    val resolvedLikedCount: Int get() = if (likedTrackIds.isNotEmpty()) likedTrackIds.size else likedSongsCount
    val resolvedPlaylistsCount: Int get() = if (playlists.isNotEmpty()) playlists.size else playlistsCount
}

@Serializable
data class RivoLoginResponse(
    val success: Boolean = false,
    val token: String = "",
    val user: RivoUserDto? = null,
    val error: String? = null,
)

@Serializable
data class RivoProfileResponse(
    val success: Boolean = false,
    val user: RivoUserDto? = null,
    val error: String? = null,
)

@Serializable
data class RivoToggleVisibilityResponse(
    val success: Boolean = false,
    val isPublic: Boolean? = null,
    val error: String? = null,
)

@Serializable
data class RivoFollowArtistRequest(
    val artistName: String,
)

@Serializable
data class RivoFollowArtistResponse(
    val success: Boolean = false,
    val isFollowing: Boolean = false,
    val followedArtists: List<String> = emptyList(),
    val followingCount: Int = 0,
    val error: String? = null,
)

@Serializable
data class RivoFriendsResponse(
    val success: Boolean = false,
    val friends: List<RivoUserDto> = emptyList(),
)

@Serializable
data class RivoUserSearchResponse(
    val success: Boolean = false,
    val users: List<RivoUserDto> = emptyList(),
)

@Serializable
data class RivoFollowersResponse(
    val success: Boolean = false,
    val followers: List<RivoUserDto> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class RivoFollowingResponse(
    val success: Boolean = false,
    val following: List<RivoUserDto> = emptyList(),
    val users: List<RivoUserDto> = emptyList(),
    val artists: List<RivoUserDto> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class RivoDiscordStatus(
    val linked: Boolean = false,
    val username: String = "",
    val enabled: Boolean = true,
    val linkCode: String = "",
)

@Serializable
data class RivoLinkCodeResponse(
    val success: Boolean = false,
    val code: String = "",
    val error: String? = null,
)

@Serializable
data class RivoListeningTrackPayload(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val cover: String = "",
    val duration: Double = 0.0,
    val isPlaying: Boolean = false,
) {
    val resolvedCover: String get() = resolveRivoMediaUrl(cover)
}

@Serializable
data class RivoListeningRequest(
    val track: RivoListeningTrackPayload? = null,
    val isPlaying: Boolean = false,
    val currentTime: Double = 0.0,
)

@Serializable
data class RivoChatReactionDto(
    val emoji: String = "",
    val userId: String = "",
)

@Serializable
data class RivoJamInvitePayload(
    val roomCode: String = "",
    val hostName: String = "",
    val hostAvatar: String = "",
)

@Serializable
data class RivoChatMessageDto(
    @SerialName("_id") val id: String = "",
    val sender: String = "",
    val recipient: String = "",
    val text: String = "",
    val read: Boolean = false,
    val createdAt: String = "",
    val reactions: List<RivoChatReactionDto> = emptyList(),
    val jamInvite: RivoJamInvitePayload? = null,
)

@Serializable
data class RivoReactRequest(
    val messageId: String,
    val emoji: String,
)

@Serializable
data class RivoReactResponse(
    val success: Boolean = false,
    val reactions: List<RivoChatReactionDto> = emptyList(),
)

@Serializable
data class RivoConversationDto(
    val user: RivoUserDto = RivoUserDto(),
    val lastMessage: RivoChatMessageDto? = null,
    val unreadCount: Int = 0,
)

@Serializable
data class RivoConversationsResponse(
    val conversations: List<RivoConversationDto> = emptyList(),
)

@Serializable
data class RivoMessagesResponse(
    val messages: List<RivoChatMessageDto> = emptyList(),
    val hasMore: Boolean = false,
)

@Serializable
data class RivoSendMessageRequest(
    val recipientId: String,
    val text: String,
    val jamInvite: RivoJamInvitePayload? = null,
)

@Serializable
data class RivoSendMessageResponse(
    val success: Boolean = false,
    val message: RivoChatMessageDto? = null,
    val error: String? = null,
)

@Serializable
data class RivoFriendActivityDto(
    val id: String = "",
    @SerialName("_id") val mongoId: String = "",
    val name: String = "",
    val avatar: String = "",
    val isVerified: Boolean = false,
    val isOnline: Boolean = false,
    val isLive: Boolean = false,
    val lastActive: String = "",
    val updatedAt: String = "",
    val currentListening: RivoListeningTrackPayload? = null,
) {
    val resolvedId: String get() = id.ifBlank { mongoId }
    val resolvedAvatar: String get() = resolveRivoMediaUrl(avatar)
}

@Serializable
data class RivoActivitiesResponse(
    val success: Boolean = false,
    val activities: List<RivoFriendActivityDto> = emptyList(),
)

@Serializable
data class RivoLeaderboardEntryDto(
    val id: String = "",
    val rank: Int = 0,
    val name: String = "",
    val avatar: String = "",
    val minutes: Long = 0L,
    val seconds: Long = 0L,
    val weeklySeconds: Long = 0L,
    val weeklyMinutes: Long = 0L,
    val totalSeconds: Long = 0L,
    val totalMinutes: Long = 0L,
    val topSong: String = "",
    val isVerified: Boolean = false,
    val isCurrentUser: Boolean = false,
) {
    val resolvedAvatar: String get() = resolveRivoMediaUrl(avatar)
}

@Serializable
data class RivoLeaderboardResponse(
    val success: Boolean = false,
    val currentWeek: String = "",
    val timeframe: String = "weekly",
    val leaderboard: List<RivoLeaderboardEntryDto> = emptyList(),
    val weeklyLeaderboard: List<RivoLeaderboardEntryDto> = emptyList(),
    val allTimeLeaderboard: List<RivoLeaderboardEntryDto> = emptyList(),
)

@Serializable
data class RivoConnectCache(
    val userId: String = "",
    val profile: RivoUserDto? = null,
    val conversations: List<RivoConversationDto> = emptyList(),
    val friends: List<RivoUserDto> = emptyList(),
    val followingList: List<RivoUserDto> = emptyList(),
    val leaderboard: RivoLeaderboardResponse = RivoLeaderboardResponse(),
)
