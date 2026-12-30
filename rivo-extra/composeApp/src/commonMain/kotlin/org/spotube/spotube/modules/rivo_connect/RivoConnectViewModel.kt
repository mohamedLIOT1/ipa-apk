package org.spotube.spotube.modules.rivo_connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.spotube.spotube.core.rivo.RivoChatMessageDto
import org.spotube.spotube.core.rivo.RivoConnectService
import org.spotube.spotube.core.rivo.RivoConversationDto
import org.spotube.spotube.core.rivo.RivoDiscordStatus
import org.spotube.spotube.core.rivo.RivoFriendActivityDto
import org.spotube.spotube.core.rivo.RivoLeaderboardResponse
import org.spotube.spotube.core.rivo.RivoPlaylistDto
import org.spotube.spotube.core.rivo.RivoTopTrackDto
import org.spotube.spotube.core.rivo.RivoUserDto
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.modules.settings.UserSettings

enum class RivoConnectTab { CHATS, FOLLOWING }

enum class RivoSocialDialog { NONE, FOLLOWERS, FOLLOWING }

data class RivoConnectUiState(
    val isLoggedIn: Boolean = false,
    val userName: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userAvatar: String = "",
    val userBio: String = "",
    val userRole: String = "MEMBER",
    val isVerified: Boolean = false,
    val isAdmin: Boolean = false,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val playlistsCount: Int = 0,
    val likedSongsCount: Int = 0,
    val userPlaylists: List<RivoPlaylistDto> = emptyList(),
    val totalListeningSeconds: Long = 0L,
    val weeklyListeningSeconds: Long = 0L,
    val topTrack: RivoTopTrackDto? = null,
    val leaderboard: RivoLeaderboardResponse = RivoLeaderboardResponse(),
    val discordSyncEnabled: Boolean = true,
    val discordStatus: RivoDiscordStatus = RivoDiscordStatus(),
    val conversations: List<RivoConversationDto> = emptyList(),
    val friends: List<RivoUserDto> = emptyList(),
    val followersList: List<RivoUserDto> = emptyList(),
    val followingList: List<RivoUserDto> = emptyList(),
    val socialDialog: RivoSocialDialog = RivoSocialDialog.NONE,
    val isSocialLoading: Boolean = false,
    val friendsActivity: List<RivoFriendActivityDto> = emptyList(),
    val activeChatUser: RivoUserDto? = null,
    val activeMessages: List<RivoChatMessageDto> = emptyList(),
    val activeTab: RivoConnectTab = RivoConnectTab.CHATS,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class RivoConnectViewModel(
    private val service: RivoConnectService,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val activeChatUser = MutableStateFlow<RivoUserDto?>(null)
    private val activeTab = MutableStateFlow(RivoConnectTab.CHATS)
    private val socialDialog = MutableStateFlow(RivoSocialDialog.NONE)
    private var chatPollJob: Job? = null

    private val primaryFlow = combine(
        settingsRepository.userSettings,
        service.profile,
        service.discordStatus,
        service.conversations,
        service.friends,
    ) { settings, profile, discord, conversations, friends ->
        PrimarySlice(settings, profile, discord, conversations, friends)
    }

    private val secondaryFlow = combine(
        service.friendsActivity,
        service.activeMessages,
        activeChatUser,
        activeTab,
        service.isLoading,
    ) { activities, messages, chatUser, tab, loading ->
        SecondarySlice(activities, messages, chatUser, tab, loading)
    }

    private val socialFlow = combine(
        service.followersList,
        service.followingList,
        socialDialog,
        service.isSocialLoading,
        service.errorMessage,
    ) { followers, following, dialog, socialLoading, error ->
        SocialSlice(followers, following, dialog, socialLoading, error)
    }

    val uiState: StateFlow<RivoConnectUiState> = combine(
        primaryFlow,
        secondaryFlow,
        socialFlow,
        service.leaderboard,
    ) { primary, secondary, social, leaderboard ->
        val profile = primary.profile
        val roleText = when {
            profile?.isAdmin == true -> "ADMIN"
            !profile?.role.isNullOrBlank() && profile?.role?.lowercase() == "admin" -> "ADMIN"
            else -> "MEMBER"
        }
        RivoConnectUiState(
            isLoggedIn = primary.settings.rivoAuthToken.isNotBlank(),
            userName = profile?.name?.ifBlank { primary.settings.rivoUserName } ?: primary.settings.rivoUserName,
            userId = profile?.resolvedId?.ifBlank { primary.settings.rivoUserId } ?: primary.settings.rivoUserId,
            userEmail = profile?.email.orEmpty(),
            userAvatar = profile?.resolvedAvatar.orEmpty(),
            userBio = profile?.bio.orEmpty(),
            userRole = roleText,
            isVerified = profile?.isVerified ?: false,
            isAdmin = profile?.isAdmin ?: false,
            followersCount = profile?.followersCount ?: social.followers.size,
            followingCount = profile?.followingCount ?: primary.friends.size,
            playlistsCount = profile?.resolvedPlaylistsCount ?: 0,
            likedSongsCount = profile?.resolvedLikedCount ?: 0,
            userPlaylists = profile?.playlists.orEmpty(),
            totalListeningSeconds = profile?.totalListeningSeconds ?: 0L,
            weeklyListeningSeconds = profile?.weeklyListeningSeconds ?: 0L,
            topTrack = profile?.topTrack,
            leaderboard = leaderboard,
            discordSyncEnabled = primary.settings.rivoDiscordSyncEnabled,
            discordStatus = primary.discord,
            conversations = primary.conversations,
            friends = primary.friends,
            followersList = social.followers,
            followingList = social.following,
            socialDialog = social.dialog,
            isSocialLoading = social.isLoading,
            friendsActivity = secondary.activities,
            activeChatUser = secondary.chatUser,
            activeMessages = secondary.messages,
            activeTab = secondary.tab,
            isLoading = secondary.loading,
            errorMessage = social.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RivoConnectUiState())

    init {
        viewModelScope.launch {
            service.refreshAll()
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch { service.login(identifier, password) }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch { service.register(name, email, password) }
    }

    fun logout() {
        chatPollJob?.cancel()
        activeChatUser.value = null
        socialDialog.value = RivoSocialDialog.NONE
        viewModelScope.launch { service.logout() }
    }

    fun refresh() {
        viewModelScope.launch {
            service.refreshAll()
            activeChatUser.value?.let { service.loadMessages(it.resolvedId) }
        }
    }

    fun refreshFriendsActivity() {
        viewModelScope.launch { service.refreshFriendsActivity() }
    }

    fun refreshLeaderboard() {
        viewModelScope.launch { service.refreshLeaderboard() }
    }

    fun updateBio(newBio: String) {
        viewModelScope.launch { service.updateProfile(bio = newBio) }
    }

    fun updateName(newName: String) {
        viewModelScope.launch { service.updateProfile(name = newName) }
    }

    fun togglePlaylistVisibility(playlistId: String) {
        viewModelScope.launch { service.togglePlaylistVisibility(playlistId) }
    }

    fun selectTab(tab: RivoConnectTab) {
        activeTab.value = tab
        viewModelScope.launch {
            if (tab == RivoConnectTab.FOLLOWING) service.refreshFriends()
            else service.refreshConversations()
        }
    }

    fun openSocialDialog(followers: Boolean) {
        socialDialog.value = if (followers) RivoSocialDialog.FOLLOWERS else RivoSocialDialog.FOLLOWING
        viewModelScope.launch { service.loadSocialList(followers) }
    }

    fun closeSocialDialog() {
        socialDialog.value = RivoSocialDialog.NONE
    }

    fun setDiscordSync(enabled: Boolean) {
        viewModelScope.launch { service.setDiscordSyncEnabled(enabled) }
    }

    fun generateDiscordLinkCode() {
        viewModelScope.launch { service.generateDiscordLinkCode() }
    }

    val hasMoreMessages: StateFlow<Boolean> = service.hasMoreMessages
    val isLoadingOlderMessages: StateFlow<Boolean> = service.isLoadingOlderMessages

    fun openChat(user: RivoUserDto) {
        activeChatUser.value = user
        service.clearActiveMessages()
        service.markConversationReadLocally(user.resolvedId)
        chatPollJob?.cancel()
        chatPollJob = viewModelScope.launch {
            while (isActive) {
                service.loadMessages(user.resolvedId)
                delay(5000)
            }
        }
    }

    fun refreshConversations() {
        viewModelScope.launch { service.refreshConversations() }
    }

    fun loadOlderMessages() {
        val target = activeChatUser.value ?: return
        viewModelScope.launch { service.loadOlderMessages(target.resolvedId) }
    }

    fun closeChat() {
        chatPollJob?.cancel()
        activeChatUser.value = null
    }

    fun sendMessage(text: String) {
        val target = activeChatUser.value ?: return
        viewModelScope.launch { service.sendMessage(target.resolvedId, text) }
    }

    fun sendJamInvite(roomCode: String) {
        val target = activeChatUser.value ?: return
        viewModelScope.launch { service.sendJamInvite(target.resolvedId, roomCode) }
    }

    fun reactToMessage(messageId: String, emoji: String) {
        viewModelScope.launch { service.reactToMessage(messageId, emoji) }
    }

    override fun onCleared() {
        chatPollJob?.cancel()
        super.onCleared()
    }

    private data class PrimarySlice(
        val settings: UserSettings,
        val profile: RivoUserDto?,
        val discord: RivoDiscordStatus,
        val conversations: List<RivoConversationDto>,
        val friends: List<RivoUserDto>,
    )

    private data class SecondarySlice(
        val activities: List<RivoFriendActivityDto>,
        val messages: List<RivoChatMessageDto>,
        val chatUser: RivoUserDto?,
        val tab: RivoConnectTab,
        val loading: Boolean,
    )

    private data class SocialSlice(
        val followers: List<RivoUserDto>,
        val following: List<RivoUserDto>,
        val dialog: RivoSocialDialog,
        val isLoading: Boolean,
        val error: String?,
    )
}
