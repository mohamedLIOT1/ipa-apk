package org.spotube.spotube.core.rivo

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.modules.downloads.DownloadManager
import org.spotube.spotube.modules.settings.SettingsRepository

class RivoConnectService(
    private val httpClientFactory: HttpClientFactory,
    private val audioPlayer: AudioPlayerInterface,
    private val settingsRepository: SettingsRepository,
    private val paths: Paths,
    private val downloadManager: DownloadManager,
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val _profile = MutableStateFlow<RivoUserDto?>(null)
    val profile: StateFlow<RivoUserDto?> = _profile.asStateFlow()

    private val _discordStatus = MutableStateFlow(RivoDiscordStatus())
    val discordStatus: StateFlow<RivoDiscordStatus> = _discordStatus.asStateFlow()

    private val _conversations = MutableStateFlow<List<RivoConversationDto>>(emptyList())
    val conversations: StateFlow<List<RivoConversationDto>> = _conversations.asStateFlow()

    private val _friends = MutableStateFlow<List<RivoUserDto>>(emptyList())
    val friends: StateFlow<List<RivoUserDto>> = _friends.asStateFlow()

    private val _followersList = MutableStateFlow<List<RivoUserDto>>(emptyList())
    val followersList: StateFlow<List<RivoUserDto>> = _followersList.asStateFlow()

    private val _followingList = MutableStateFlow<List<RivoUserDto>>(emptyList())
    val followingList: StateFlow<List<RivoUserDto>> = _followingList.asStateFlow()

    private val _friendsActivity = MutableStateFlow<List<RivoFriendActivityDto>>(emptyList())
    val friendsActivity: StateFlow<List<RivoFriendActivityDto>> = _friendsActivity.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<RivoChatMessageDto>>(emptyList())
    val activeMessages: StateFlow<List<RivoChatMessageDto>> = _activeMessages.asStateFlow()

    private val _hasMoreMessages = MutableStateFlow(false)
    val hasMoreMessages: StateFlow<Boolean> = _hasMoreMessages.asStateFlow()

    private val _isLoadingOlderMessages = MutableStateFlow(false)
    val isLoadingOlderMessages: StateFlow<Boolean> = _isLoadingOlderMessages.asStateFlow()

    private val _leaderboard = MutableStateFlow(RivoLeaderboardResponse())
    val leaderboard: StateFlow<RivoLeaderboardResponse> = _leaderboard.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSocialLoading = MutableStateFlow(false)
    val isSocialLoading: StateFlow<Boolean> = _isSocialLoading.asStateFlow()

    init {
        observePlaybackForDiscordSync()
        scope.launch {
            restoreCache()
            refreshAll()
        }
    }

    private fun cacheFilePath() = "${paths.getApplicationCacheDirPath()}/rivo_connect_cache.json".toPath()

    private suspend fun restoreCache() {
        val settings = settingsRepository.userSettings.first()
        if (settings.rivoAuthToken.isBlank()) return
        runCatching {
            val file = cacheFilePath()
            if (!FileSystem.SYSTEM.exists(file)) return
            val raw = FileSystem.SYSTEM.read(file) { readUtf8() }
            val cached = json.decodeFromString<RivoConnectCache>(raw)
            if (settings.rivoUserId.isNotBlank() && cached.userId.isNotBlank() && cached.userId != settings.rivoUserId) {
                return
            }
            cached.profile?.let { if (_profile.value == null) _profile.value = it }
            if (_conversations.value.isEmpty() && cached.conversations.isNotEmpty()) {
                _conversations.value = cached.conversations
            }
            if (_friends.value.isEmpty() && cached.friends.isNotEmpty()) {
                _friends.value = cached.friends
            }
            if (_followingList.value.isEmpty() && cached.followingList.isNotEmpty()) {
                _followingList.value = cached.followingList
            }
            if (_leaderboard.value.weeklyLeaderboard.isEmpty() && cached.leaderboard.weeklyLeaderboard.isNotEmpty()) {
                _leaderboard.value = cached.leaderboard
            }
        }
    }

    private fun persistCache() {
        scope.launch {
            runCatching {
                val uid = _profile.value?.resolvedId ?: settingsRepository.userSettings.first().rivoUserId
                val snapshot = RivoConnectCache(
                    userId = uid,
                    profile = _profile.value,
                    conversations = _conversations.value,
                    friends = _friends.value,
                    followingList = _followingList.value,
                    leaderboard = _leaderboard.value,
                )
                FileSystem.SYSTEM.write(cacheFilePath()) {
                    writeUtf8(json.encodeToString(RivoConnectCache.serializer(), snapshot))
                }
            }
        }
    }

    private data class PlaybackPresenceKey(
        val token: String,
        val discordEnabled: Boolean,
        val playerState: PlayerState,
        val mediaUrl: String?,
        val mediaTitle: String?,
        val mediaArtist: String?,
        val mediaCover: String?,
        val hasDuration: Boolean,
    )

    private fun observePlaybackForDiscordSync() {
        scope.launch {
            combine(
                settingsRepository.userSettings,
                audioPlayer.playerStateFlow,
                audioPlayer.currentMediaItemFlow,
                audioPlayer.durationFlow.map { it.inWholeSeconds > 0 }.distinctUntilChanged(),
            ) { settings, playerState, mediaItem, hasDuration ->
                PlaybackPresenceKey(
                    token = settings.rivoAuthToken,
                    discordEnabled = settings.rivoDiscordSyncEnabled,
                    playerState = playerState,
                    mediaUrl = mediaItem?.url,
                    mediaTitle = mediaItem?.title,
                    mediaArtist = mediaItem?.artist,
                    mediaCover = mediaItem?.coverURL,
                    hasDuration = hasDuration,
                )
            }
                .distinctUntilChanged()
                .collect { key ->
                    val token = key.token
                    if (token.isBlank() || !key.discordEnabled) return@collect
                    val mediaItem = audioPlayer.currentMediaItemFlow.value
                    val isPlaying = key.playerState == PlayerState.PLAYING
                    val track = mediaItem?.let { item ->
                        val isLocal = !item.url.startsWith("http://", ignoreCase = true) &&
                            !item.url.startsWith("https://", ignoreCase = true)
                        val localMatch = if (isLocal || item.coverURL.isBlank()) {
                            downloadManager.downloadsFlow.value.firstOrNull { it.savedPath == item.url }
                                ?: downloadManager.findLocalDownload(
                                    trackId = "",
                                    title = item.title,
                                    artists = item.artist.split(',').map(String::trim).filter(String::isNotBlank),
                                )
                        } else null
                        val resolvedId = localMatch?.trackId?.takeIf { it.isNotBlank() }
                            ?: if (isLocal) item.title.trim().lowercase().replace(Regex("\\s+"), "-") else item.url
                        val resolvedCover = item.coverURL.takeIf { it.startsWith("http", ignoreCase = true) }
                            ?: localMatch?.artworkUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                            .orEmpty()
                        val playerDurSec = audioPlayer.durationFlow.value.inWholeSeconds.toDouble()
                        val resolvedDurSec = if (playerDurSec > 0.0) playerDurSec
                            else ((localMatch?.durationMs ?: 0L) / 1000.0)
                        RivoListeningTrackPayload(
                            id = resolvedId,
                            title = item.title,
                            artist = item.artist,
                            cover = resolvedCover,
                            duration = resolvedDurSec,
                            isPlaying = isPlaying,
                        )
                    }
                    val posSec = audioPlayer.positionFlow.value.inWholeSeconds.toDouble()
                    runCatching {
                        httpClientFactory.json.post("$RIVO_API_BASE/users/listening-activity") {
                            header(HttpHeaders.Authorization, "Bearer $token")
                            contentType(ContentType.Application.Json)
                            setBody(RivoListeningRequest(track, isPlaying, posSec))
                        }
                    }
                }
        }
    }

    suspend fun login(identifier: String, password: String): Boolean {
        return handleAuthCall(
            endpoint = "$RIVO_API_BASE/auth/login",
            body = json.encodeToString(
                RivoLoginRequest.serializer(),
                RivoLoginRequest(identifier.trim(), password.replace("\r", "").replace("\n", ""))
            ),
        )
    }

    suspend fun register(name: String, email: String, password: String): Boolean {
        return handleAuthCall(
            endpoint = "$RIVO_API_BASE/auth/register",
            body = json.encodeToString(
                RivoRegisterRequest.serializer(),
                RivoRegisterRequest(name.trim(), email.trim().lowercase(), password.replace("\r", "").replace("\n", ""))
            ),
        )
    }

    private suspend fun handleAuthCall(endpoint: String, body: String): Boolean {
        _isLoading.value = true
        _errorMessage.value = null
        return try {
            val res = httpClientFactory.json.post(endpoint) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            val parsed = json.decodeFromString<RivoLoginResponse>(res.body<String>())
            if (res.status.isSuccess() && parsed.token.isNotBlank() && parsed.user != null) {
                val current = settingsRepository.userSettings.first()
                settingsRepository.updateSettings(
                    current.copy(
                        rivoAuthToken = parsed.token,
                        rivoUserName = parsed.user.name,
                        rivoUserId = parsed.user.resolvedId,
                        rivoUserAvatar = parsed.user.resolvedAvatar,
                    )
                )
                _profile.value = parsed.user
                refreshAll()
                true
            } else {
                _errorMessage.value = parsed.error ?: "Authentication failed"
                false
            }
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "Network error"
            false
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun logout() {
        val current = settingsRepository.userSettings.first()
        if (current.rivoAuthToken.isNotBlank()) {
            runCatching {
                httpClientFactory.json.post("$RIVO_API_BASE/auth/logout") {
                    header(HttpHeaders.Authorization, "Bearer ${current.rivoAuthToken}")
                }
            }
        }
        settingsRepository.updateSettings(
            current.copy(rivoAuthToken = "", rivoUserName = "", rivoUserId = "", rivoUserAvatar = "")
        )
        _profile.value = null
        _conversations.value = emptyList()
        _friends.value = emptyList()
        _followersList.value = emptyList()
        _followingList.value = emptyList()
        _activeMessages.value = emptyList()
        _friendsActivity.value = emptyList()
        _leaderboard.value = RivoLeaderboardResponse()
        _discordStatus.value = RivoDiscordStatus()
        runCatching { FileSystem.SYSTEM.delete(cacheFilePath()) }
    }

    suspend fun setDiscordSyncEnabled(enabled: Boolean) {
        val current = settingsRepository.userSettings.first()
        settingsRepository.updateSettings(current.copy(rivoDiscordSyncEnabled = enabled))
    }

    suspend fun refreshAll() {
        val settings = settingsRepository.userSettings.first()
        val token = settings.rivoAuthToken
        if (token.isBlank()) return
        refreshMe(token)
        refreshDiscordStatus(token)
        refreshConversations(token)
        refreshFriends(token)
        refreshFriendsActivity(token)
        refreshLeaderboard(token)
        persistCache()
    }

    suspend fun refreshMe(tokenOverride: String? = null) {
        val token = tokenOverride ?: settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/auth/me") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoProfileResponse>(res.body())
                if (parsed.user != null) {
                    _profile.value = parsed.user
                    val current = settingsRepository.userSettings.first()
                    if (parsed.user.resolvedAvatar != current.rivoUserAvatar ||
                        (parsed.user.name.isNotBlank() && parsed.user.name != current.rivoUserName)
                    ) {
                        settingsRepository.updateSettings(
                            current.copy(
                                rivoUserName = parsed.user.name.ifBlank { current.rivoUserName },
                                rivoUserAvatar = parsed.user.resolvedAvatar,
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun updateProfile(name: String? = null, bio: String? = null): Boolean {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return false
        _isLoading.value = true
        return try {
            val payload = json.encodeToString(
                RivoUpdateProfileRequest.serializer(),
                RivoUpdateProfileRequest(name = name?.trim(), bio = bio?.trim())
            )
            val res = httpClientFactory.json.post("$RIVO_API_BASE/auth/update-profile") {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoProfileResponse>(res.body())
                if (parsed.user != null) {
                    _profile.value = parsed.user
                    val current = settingsRepository.userSettings.first()
                    if (parsed.user.name.isNotBlank() && parsed.user.name != current.rivoUserName) {
                        settingsRepository.updateSettings(current.copy(rivoUserName = parsed.user.name))
                    }
                }
                true
            } else false
        } catch (_: Exception) {
            false
        } finally {
            _isLoading.value = false
        }
    }

    fun isRivoLoggedIn(): Boolean = _profile.value != null

    fun isFollowingArtist(artistName: String): Boolean {
        val clean = artistName.trim()
        if (clean.isBlank()) return false
        val inProfile = _profile.value?.followedArtists?.any { it.equals(clean, ignoreCase = true) } == true
        val inFollowing = _followingList.value.any { it.isArtist && it.name.equals(clean, ignoreCase = true) }
        return inProfile || inFollowing
    }

    suspend fun toggleFollowArtist(artistName: String): Boolean? {
        val clean = artistName.trim()
        if (clean.isBlank()) return null
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return null
        return try {
            val res = httpClientFactory.json.post("$RIVO_API_BASE/users/follow-artist") {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(RivoFollowArtistRequest(clean))
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoFollowArtistResponse>(res.body())
                _profile.value?.let { current ->
                    _profile.value = current.copy(
                        followedArtists = parsed.followedArtists,
                        followingCount = parsed.followingCount,
                    )
                }
                loadSocialList(followers = false)
                parsed.isFollowing
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun togglePlaylistVisibility(playlistId: String): Boolean {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank() || playlistId.isBlank()) return false
        return try {
            val res = httpClientFactory.json.post("$RIVO_API_BASE/playlists/$playlistId/toggle-visibility") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoToggleVisibilityResponse>(res.body())
                val current = _profile.value
                if (current != null) {
                    val updated = current.playlists.map { pl ->
                        if (pl.id == playlistId) pl.copy(isPublic = parsed.isPublic ?: !pl.isPublic) else pl
                    }
                    _profile.value = current.copy(playlists = updated)
                }
                true
            } else false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun refreshDiscordStatus(tokenOverride: String? = null) {
        val token = tokenOverride ?: settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/discord/status") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                _discordStatus.value = json.decodeFromString<RivoDiscordStatus>(res.body())
            }
        }
    }

    suspend fun generateDiscordLinkCode() {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        _isLoading.value = true
        try {
            val res = httpClientFactory.json.post("$RIVO_API_BASE/discord/link-code") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoLinkCodeResponse>(res.body())
                if (parsed.code.isNotBlank()) {
                    _discordStatus.value = _discordStatus.value.copy(linkCode = parsed.code)
                }
            }
        } catch (_: Exception) {
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun refreshConversations(tokenOverride: String? = null) {
        val token = tokenOverride ?: settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/chat/conversations") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                _conversations.value =
                    json.decodeFromString<RivoConversationsResponse>(res.body()).conversations
                persistCache()
            }
        }
    }

    suspend fun searchUsers(query: String): List<RivoUserDto> {
        val clean = query.trim()
        if (clean.length < 2) return emptyList()
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return emptyList()
        return runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/users/search?q=${clean.encodeURLParameter()}") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                json.decodeFromString<RivoUserSearchResponse>(res.body()).users
            } else emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchUserProfile(userId: String): RivoUserDto? {
        val clean = userId.trim()
        if (clean.isBlank()) return null
        val token = settingsRepository.userSettings.first().rivoAuthToken
        return runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/users/${clean.encodeURLParameter()}/profile") {
                if (token.isNotBlank()) header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                json.decodeFromString<RivoProfileResponse>(res.body()).user
            } else null
        }.getOrNull()
    }

    suspend fun toggleFollowUser(userId: String, currentlyFollowing: Boolean): Boolean? {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank() || userId.isBlank()) return null
        val action = if (currentlyFollowing) "unfollow" else "follow"
        return runCatching {
            val res = httpClientFactory.json.post("$RIVO_API_BASE/users/${userId.encodeURLParameter()}/$action") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                refreshFriends(token)
                !currentlyFollowing
            } else null
        }.getOrNull()
    }

    suspend fun refreshFriends(tokenOverride: String? = null) {
        val token = tokenOverride ?: settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/users/friends") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                _friends.value = json.decodeFromString<RivoFriendsResponse>(res.body()).friends
            }
        }
    }

    suspend fun loadSocialList(followers: Boolean) {
        val settings = settingsRepository.userSettings.first()
        val uid = settings.rivoUserId
        if (uid.isBlank()) return
        _isSocialLoading.value = true
        try {
            val endpoint = if (followers) "followers" else "following"
            val res = httpClientFactory.json.get("$RIVO_API_BASE/users/$uid/$endpoint") {
                if (settings.rivoAuthToken.isNotBlank()) {
                    header(HttpHeaders.Authorization, "Bearer ${settings.rivoAuthToken}")
                }
            }
            if (res.status.isSuccess()) {
                val raw = res.body<String>()
                if (followers) {
                    _followersList.value = json.decodeFromString<RivoFollowersResponse>(raw).followers
                } else {
                    val parsed = json.decodeFromString<RivoFollowingResponse>(raw)
                    _followingList.value = parsed.following.ifEmpty { parsed.users + parsed.artists }
                    persistCache()
                }
            }
        } catch (_: Exception) {
        } finally {
            _isSocialLoading.value = false
        }
    }

    fun clearActiveMessages() {
        _activeMessages.value = emptyList()
        _hasMoreMessages.value = false
    }

    fun markConversationReadLocally(recipientId: String) {
        val id = recipientId.trim()
        if (id.isBlank()) return
        val current = _conversations.value
        val changed = current.any { (it.user.resolvedId == id || it.user.id == id) && it.unreadCount > 0 }
        if (!changed) return
        _conversations.value = current.map { conv ->
            if (conv.user.resolvedId == id || conv.user.id == id) conv.copy(unreadCount = 0)
            else conv
        }
        persistCache()
    }

    suspend fun loadMessages(recipientId: String, limit: Int = 25) {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        val hadUnread = _conversations.value.any {
            (it.user.resolvedId == recipientId || it.user.id == recipientId) && it.unreadCount > 0
        }
        markConversationReadLocally(recipientId)
        runCatching {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/chat/$recipientId?markRead=1&limit=$limit") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoMessagesResponse>(res.body())
                val prevLastId = _activeMessages.value.lastOrNull()?.id
                val existingOlder = _activeMessages.value.filter { old ->
                    parsed.messages.none { it.id == old.id } &&
                        (parsed.messages.firstOrNull()?.createdAt?.let { old.createdAt < it } == true)
                }
                if (existingOlder.isEmpty()) {
                    _hasMoreMessages.value = parsed.hasMore
                }
                _activeMessages.value = (existingOlder + parsed.messages).distinctBy { it.id.ifBlank { "${it.sender}-${it.createdAt}-${it.text}" } }
                if (hadUnread || parsed.messages.lastOrNull()?.id != prevLastId) {
                    runCatching {
                        httpClientFactory.json.post("$RIVO_API_BASE/chat/$recipientId/read") {
                            header(HttpHeaders.Authorization, "Bearer $token")
                        }
                    }
                    refreshConversations(token)
                }
            }
        }
    }

    suspend fun loadOlderMessages(recipientId: String, limit: Int = 25) {
        if (_isLoadingOlderMessages.value || !_hasMoreMessages.value) return
        val oldestCreatedAt = _activeMessages.value.firstOrNull()?.createdAt?.takeIf { it.isNotBlank() } ?: return
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        _isLoadingOlderMessages.value = true
        try {
            val res = httpClientFactory.json.get(
                "$RIVO_API_BASE/chat/$recipientId?limit=$limit&before=${oldestCreatedAt.encodeURLParameter()}"
            ) {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoMessagesResponse>(res.body())
                _hasMoreMessages.value = parsed.hasMore
                _activeMessages.value = (parsed.messages + _activeMessages.value)
                    .distinctBy { it.id.ifBlank { "${it.sender}-${it.createdAt}-${it.text}" } }
            }
        } catch (_: Exception) {
        } finally {
            _isLoadingOlderMessages.value = false
        }
    }

    suspend fun sendMessage(
        recipientId: String,
        text: String,
        jamInvite: RivoJamInvitePayload? = null,
    ): Boolean {
        val clean = text.trim()
        if (clean.isBlank() && jamInvite == null) return false
        val token = settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return false
        return try {
            val res = httpClientFactory.json.post("$RIVO_API_BASE/chat/send") {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(RivoSendMessageRequest(recipientId, clean, jamInvite))
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoSendMessageResponse>(res.body())
                parsed.message?.let { msg -> _activeMessages.value = _activeMessages.value + msg }
                refreshConversations(token)
                true
            } else false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun reactToMessage(messageId: String, emoji: String) {
        val token = settingsRepository.userSettings.first().rivoAuthToken
        val myId = _profile.value?.resolvedId ?: settingsRepository.userSettings.first().rivoUserId
        if (token.isBlank() || messageId.isBlank() || emoji.isBlank()) return

        // Optimistic toggle
        if (myId.isNotBlank()) {
            _activeMessages.value = _activeMessages.value.map { msg ->
                if (msg.id != messageId) msg
                else {
                    val list = msg.reactions.toMutableList()
                    val existingIdx = list.indexOfFirst { it.userId == myId && it.emoji == emoji }
                    if (existingIdx >= 0) list.removeAt(existingIdx)
                    else list.add(RivoChatReactionDto(emoji = emoji, userId = myId))
                    msg.copy(reactions = list)
                }
            }
        }

        runCatching {
            val res = httpClientFactory.json.post("$RIVO_API_BASE/chat/react") {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(RivoReactRequest(messageId, emoji))
            }
            if (res.status.isSuccess()) {
                val parsed = json.decodeFromString<RivoReactResponse>(res.body())
                _activeMessages.value = _activeMessages.value.map { msg ->
                    if (msg.id == messageId) msg.copy(reactions = parsed.reactions) else msg
                }
            }
        }
    }

    suspend fun sendJamInvite(recipientId: String, roomCode: String): Boolean {
        val code = roomCode.trim().uppercase()
        if (code.isBlank()) return false
        val me = _profile.value
        val invite = RivoJamInvitePayload(
            roomCode = code,
            hostName = me?.name?.ifBlank { "Listener" } ?: "Listener",
            hostAvatar = me?.resolvedAvatar.orEmpty(),
        )
        return sendMessage(
            recipientId = recipientId,
            text = "📻 Let's listen together in real-time! Jam Room: $code",
            jamInvite = invite,
        )
    }

    suspend fun refreshFriendsActivity(tokenOverride: String? = null) {
        val token = tokenOverride ?: settingsRepository.userSettings.first().rivoAuthToken
        if (token.isBlank()) return
        _isLoading.value = true
        try {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/users/listening-activity") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                _friendsActivity.value =
                    json.decodeFromString<RivoActivitiesResponse>(res.body()).activities
            }
        } catch (_: Exception) {
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun refreshLeaderboard(tokenOverride: String? = null) {
        val token = tokenOverride ?: settingsRepository.userSettings.first().rivoAuthToken
        _isLoading.value = true
        try {
            val res = httpClientFactory.json.get("$RIVO_API_BASE/stats/leaderboard") {
                if (token.isNotBlank()) header(HttpHeaders.Authorization, "Bearer $token")
            }
            if (res.status.isSuccess()) {
                _leaderboard.value = json.decodeFromString<RivoLeaderboardResponse>(res.body())
            }
        } catch (_: Exception) {
        } finally {
            _isLoading.value = false
        }
    }
}
