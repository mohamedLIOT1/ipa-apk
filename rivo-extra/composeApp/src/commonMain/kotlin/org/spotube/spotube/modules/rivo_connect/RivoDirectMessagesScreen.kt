package org.spotube.spotube.modules.rivo_connect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.core.ui.theming.AppIcon
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.MessageSquare
import compose.icons.feathericons.Search
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.jam.JamRoomService
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoConversationDto
import org.spotube.spotube.core.rivo.RivoUserDto
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

@Composable
fun RivoDirectMessagesScreen(
    navigationCommands: NavigationCommands,
    viewModel: RivoConnectViewModel = koinViewModel(),
    jamRoomService: JamRoomService = koinInject(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hasMoreMessages by viewModel.hasMoreMessages.collectAsStateWithLifecycle()
    val isLoadingOlderMessages by viewModel.isLoadingOlderMessages.collectAsStateWithLifecycle()
    val activeJamCode by jamRoomService.roomCode.collectAsStateWithLifecycle()
    val bottomInset = LocalAppShellBottomInset.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (state.isLoggedIn && state.conversations.isEmpty()) {
            viewModel.refresh()
        }
    }

    val activeChat = state.activeChatUser
    if (activeChat != null) {
        RivoChatThreadContent(
            targetUser = activeChat,
            myUserId = state.userId,
            messages = state.activeMessages,
            hasMoreMessages = hasMoreMessages,
            isLoadingOlderMessages = isLoadingOlderMessages,
            activeJamCode = activeJamCode,
            onBack = viewModel::closeChat,
            onClose = { navigationCommands.pop() },
            onSendMessage = viewModel::sendMessage,
            onReactToMessage = viewModel::reactToMessage,
            onLoadMore = viewModel::loadOlderMessages,
            onJamButtonClick = {
                val code = activeJamCode
                if (!code.isNullOrBlank()) {
                    viewModel.sendJamInvite(code)
                } else {
                    scope.launch {
                        jamRoomService.createRoom().onSuccess { newCode ->
                            viewModel.sendJamInvite(newCode)
                        }
                    }
                }
            },
            onJoinJamCode = { code ->
                scope.launch {
                    jamRoomService.joinRoom(code)
                    navigationCommands.navigateTo(Routes.Jam)
                }
            },
        )
        return
    }

    val filteredConversations = remember(state.conversations, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.conversations
        else state.conversations.filter { it.user.name.lowercase().contains(q) }
    }
    val filteredFriends = remember(state.friends, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.friends
        else state.friends.filter { it.name.lowercase().contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RivoScreenBg)
    ) {
        RivoModalHeader(
            icon = FeatherIcons.MessageSquare,
            title = "DIRECT MESSAGES",
            subtitle = "Chat with followed listeners",
            onClose = { navigationCommands.pop() },
        )

        if (!state.isLoggedIn) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                RivoLoginCard(
                    isLoading = state.isLoading,
                    errorMessage = state.errorMessage,
                    onLogin = viewModel::login,
                    onRegister = viewModel::register,
                )
            }
            return@Column
        }

        // Search followers / friends input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RivoCardBg)
                .border(1.dp, RivoBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppIcon(
                imageVector = FeatherIcons.Search,
                contentDescription = "Search",
                tint = RivoMuted,
                modifier = Modifier.size(15.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search followers / friends...",
                        color = Color(0xFF647873),
                        fontSize = 12.5.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(RivoTeal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Exact Rivo Tabs: CHATS (N) | FOLLOWING (N)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DmTabPill(
                label = "CHATS (${state.conversations.size})",
                selected = state.activeTab == RivoConnectTab.CHATS,
                onClick = { viewModel.selectTab(RivoConnectTab.CHATS) },
                modifier = Modifier.weight(1f),
            )
            DmTabPill(
                label = "FOLLOWING (${state.friends.size})",
                selected = state.activeTab == RivoConnectTab.FOLLOWING,
                onClick = { viewModel.selectTab(RivoConnectTab.FOLLOWING) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (state.activeTab == RivoConnectTab.CHATS) {
                if (filteredConversations.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (state.isLoading) "Loading conversations..." else "No conversations yet.",
                                color = RivoMuted,
                                fontSize = 13.sp,
                            )
                        }
                    }
                } else {
                    items(filteredConversations, key = { it.user.resolvedId.ifBlank { it.user.name } }) { conv ->
                        DmConversationRow(conv = conv, onClick = { viewModel.openChat(conv.user) })
                    }
                }
            } else {
                if (filteredFriends.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Follow friends to chat with them here.", color = RivoMuted, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(filteredFriends, key = { it.resolvedId.ifBlank { it.name } }) { friend ->
                        DmFriendRow(user = friend, onClick = { viewModel.openChat(friend) })
                    }
                }
            }
            item { Spacer(Modifier.height(bottomInset + 16.dp)) }
        }
    }
}

@Composable
private fun DmTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) RivoTeal else RivoCardBg)
            .border(1.dp, if (selected) RivoTeal else RivoBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) RivoInk else RivoMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
private fun DmConversationRow(
    conv: RivoConversationDto,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RivoAvatar(
            name = conv.user.name,
            avatarUrl = conv.user.resolvedAvatar,
            size = 44.dp,
            showOnlineDot = true,
            isOnline = conv.user.isBot,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = conv.user.name.ifBlank { "Listener" },
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (conv.user.isBot) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(RivoTealBright)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "BOT",
                            color = RivoInk,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
            Text(
                text = conv.lastMessage?.text?.ifBlank { "Tap to open chat" } ?: "Tap to open chat",
                color = RivoMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (conv.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(RivoTeal)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = conv.unreadCount.toString(),
                    color = RivoInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun DmFriendRow(
    user: RivoUserDto,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RivoAvatar(name = user.name, avatarUrl = user.resolvedAvatar, size = 44.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = user.name.ifBlank { "Listener" },
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = user.bio.ifBlank { "Tap to start chatting" },
                color = RivoMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
