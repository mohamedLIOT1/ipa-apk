package org.spotube.spotube.modules.rivo_connect

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Check
import compose.icons.feathericons.Radio
import compose.icons.feathericons.Send
import compose.icons.feathericons.Smile
import compose.icons.feathericons.X
import org.spotube.spotube.core.rivo.RivoChatMessageDto
import org.spotube.spotube.core.rivo.RivoUserDto
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

private val JamCodeRegex = Regex("JAM-[A-Z0-9]{4,8}")
private val JamLinkRegex = Regex("(?:https?://[^/]+/jam/|rivo://jam/)([A-Za-z0-9_-]{4,16})", RegexOption.IGNORE_CASE)

private val QUICK_EMOJIS = listOf("❤️", "😂", "🔥", "👍", "😮", "😢", "👏", "💀")

private val EMOJI_CATEGORIES = listOf(
    "Smiles" to listOf("😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘", "😜", "🤗", "🤔", "😏", "🥳", "😎", "🥺", "🤯"),
    "Hands" to listOf("👍", "👎", "👊", "✊", "🤞", "✌️", "🤟", "🤘", "👌", "🤌", "✋", "👋", "🤙", "💪", "🙏", "🤝", "👏", "🙌", "🫡"),
    "Hearts" to listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "💔", "💕", "💖", "🔥", "✨", "⭐", "💥", "💯", "💀", "🎉", "👑", "💎", "👀"),
    "Vibes" to listOf("🎵", "🎶", "🎧", "🎤", "📻", "☕", "🍕", "🍿", "🚀", "⚡", "🏆", "🥇", "⚽", "🎮", "💡", "🪄"),
)

private fun extractJamCodeFromMessage(msg: RivoChatMessageDto): String? {
    msg.jamInvite?.roomCode?.trim()?.takeIf { it.isNotBlank() }?.let { return it.uppercase() }
    JamLinkRegex.find(msg.text)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { return it.uppercase() }
    return JamCodeRegex.find(msg.text.uppercase())?.value
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun RivoChatThreadContent(
    targetUser: RivoUserDto,
    myUserId: String,
    messages: List<RivoChatMessageDto>,
    hasMoreMessages: Boolean,
    isLoadingOlderMessages: Boolean,
    activeJamCode: String?,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onSendMessage: (String) -> Unit,
    onReactToMessage: (String, String) -> Unit,
    onLoadMore: () -> Unit,
    onJamButtonClick: () -> Unit,
    onJoinJamCode: (String) -> Unit,
) {
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var selectedEmojiCategory by remember { mutableStateOf(0) }
    var reactingMessageId by remember { mutableStateOf<String?>(null) }

    val lastMessageKey = messages.lastOrNull()?.let { it.id.ifBlank { "${it.sender}-${it.createdAt}-${it.text}" } }
    LaunchedEffect(targetUser.resolvedId, lastMessageKey) {
        if (messages.isNotEmpty()) {
            val targetIdx = (messages.size + (if (hasMoreMessages) 1 else 0) - 1).coerceAtLeast(0)
            listState.scrollToItem(targetIdx)
        }
    }

    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val bottomInset = LocalAppShellBottomInset.current
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val composerBottomPadding = maxOf(bottomInset, imeBottom)
    Column(modifier = Modifier.fillMaxSize().background(RivoScreenBg)) {
        // Thread Header (matches chat.jpg pixel-for-pixel)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoHeaderBg)
                .padding(
                    top = statusInsets.calculateTopPadding() + 10.dp,
                    bottom = 10.dp,
                    start = 10.dp,
                    end = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.ArrowLeft,
                    contentDescription = "Back",
                    tint = RivoTealBright,
                    modifier = Modifier.size(19.dp),
                )
            }
            RivoAvatar(
                name = targetUser.name,
                avatarUrl = targetUser.resolvedAvatar,
                size = 38.dp,
                showOnlineDot = true,
                isOnline = true,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = targetUser.name.ifBlank { "Listener" },
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (targetUser.isBot) "SYSTEM BOT" else "DIRECT MESSAGE",
                    color = RivoTeal,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                )
            }
            // Top-right solid teal JAM pill button (exact match to chat.jpg!)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(RivoTealBright)
                    .clickable(onClick = onJamButtonClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Radio,
                    contentDescription = "Jam",
                    tint = RivoInk,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "JAM",
                    color = RivoInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.X,
                    contentDescription = "Close",
                    tint = Color(0xFFB5C7C2),
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF182623))
        )

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (hasMoreMessages) {
                item(key = "load-older") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF15221F))
                                .border(1.dp, RivoBorder, RoundedCornerShape(999.dp))
                                .clickable(enabled = !isLoadingOlderMessages, onClick = onLoadMore)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (isLoadingOlderMessages) "Loading..." else "↑ Load older messages",
                                color = RivoTealBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id.ifBlank { "${it.sender}-${it.createdAt}-${it.text}" } }) { msg ->
                val isMine = msg.sender == myUserId
                val jamCode = extractJamCodeFromMessage(msg)
                val timeLabel = msg.createdAt.takeIf { it.length >= 16 }?.substring(11, 16).orEmpty()
                val showQuickBar = reactingMessageId == msg.id && msg.id.isNotBlank()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (showQuickBar) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF15221F))
                                .border(1.dp, RivoBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            QUICK_EMOJIS.forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 16.sp,
                                    modifier = Modifier
                                        .clickable {
                                            reactingMessageId = null
                                            onReactToMessage(msg.id, emoji)
                                        }
                                        .padding(horizontal = 2.dp),
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                if (reactingMessageId != null) reactingMessageId = null
                            },
                            onLongClick = {
                                if (msg.id.isNotBlank()) {
                                    reactingMessageId = if (reactingMessageId == msg.id) null else msg.id
                                }
                            },
                        ),
                    ) {
                        if (!isMine) {
                            RivoAvatar(
                                name = targetUser.name,
                                avatarUrl = targetUser.resolvedAvatar,
                                size = 26.dp,
                            )
                        }
                        if (jamCode != null) {
                            JamInviteBubble(
                                code = jamCode,
                                isMine = isMine,
                                onJoin = { onJoinJamCode(jamCode) },
                            )
                        } else {
                            RegularMessageBubble(msg = msg, isMine = isMine)
                        }
                    }
                    if (msg.reactions.isNotEmpty()) {
                        val grouped = msg.reactions.groupBy { it.emoji }
                        FlowRow(
                            modifier = Modifier.padding(start = if (isMine) 0.dp else 33.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            grouped.forEach { (emoji, list) ->
                                val iReacted = list.any { it.userId == myUserId }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (iReacted) RivoTeal.copy(alpha = 0.22f) else Color(0xFF15221F))
                                        .border(
                                            1.dp,
                                            if (iReacted) RivoTeal else RivoBorder,
                                            RoundedCornerShape(999.dp),
                                        )
                                        .clickable(enabled = msg.id.isNotBlank()) {
                                            onReactToMessage(msg.id, emoji)
                                        }
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(text = emoji, fontSize = 11.sp)
                                    if (list.size > 1) {
                                        Text(
                                            text = list.size.toString(),
                                            color = if (iReacted) RivoTealBright else RivoMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Timestamp & Seen row BELOW bubble
                    Row(
                        modifier = Modifier.padding(start = if (isMine) 0.dp else 33.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (timeLabel.isNotBlank()) {
                            Text(text = timeLabel, color = RivoMuted, fontSize = 9.5.sp)
                        }
                        if (isMine && msg.read) {
                            AppIcon(
                                imageVector = FeatherIcons.Check,
                                contentDescription = "Seen",
                                tint = RivoTealBright,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(text = "Seen", color = RivoTealBright, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (showEmojiPicker) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1816))
                    .border(1.dp, RivoBorder)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EMOJI_CATEGORIES.indices.toList()) { idx ->
                        val (label, _) = EMOJI_CATEGORIES[idx]
                        val selected = selectedEmojiCategory == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) RivoTeal else Color(0xFF15221F))
                                .clickable { selectedEmojiCategory = idx }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (selected) RivoInk else RivoMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EMOJI_CATEGORIES[selectedEmojiCategory].second.forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clickable { draft += emoji }
                                .padding(4.dp),
                        )
                    }
                }
            }
        }

        // Bottom Composer Bar (Radio Jam Invite + Emoji + Input + Send)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoHeaderBg)
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp + composerBottomPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF142421))
                    .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onJamButtonClick),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Radio,
                    contentDescription = "Send Jam Invite",
                    tint = RivoTealBright,
                    modifier = Modifier.size(17.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showEmojiPicker) RivoTeal.copy(alpha = 0.2f) else Color(0xFF142421))
                    .border(1.dp, if (showEmojiPicker) RivoTeal else RivoBorder, RoundedCornerShape(10.dp))
                    .clickable { showEmojiPicker = !showEmojiPicker },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Smile,
                    contentDescription = "Emoji",
                    tint = if (showEmojiPicker) RivoTealBright else RivoMuted,
                    modifier = Modifier.size(17.dp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141D1B))
                    .border(1.dp, RivoBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = "Message ${targetUser.name.substringBefore(" ")}...",
                        color = Color(0xFF647873),
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(RivoTealBright),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val canSend = draft.isNotBlank()
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (canSend) RivoTealBright else Color(0xFF1C2B27))
                    .clickable(enabled = canSend) {
                        val toSend = draft
                        draft = ""
                        onSendMessage(toSend)
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Send,
                    contentDescription = "Send",
                    tint = if (canSend) RivoInk else RivoMuted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun RegularMessageBubble(
    msg: RivoChatMessageDto,
    isMine: Boolean,
) {
    val shape = RoundedCornerShape(
        topStart = 14.dp,
        topEnd = 14.dp,
        bottomStart = if (isMine) 14.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 14.dp,
    )
    Box(
        modifier = Modifier
            .widthIn(max = 265.dp)
            .clip(shape)
            .background(if (isMine) RivoTealBright else Color(0xFF182220))
            .border(
                1.dp,
                if (isMine) Color.Transparent else Color(0xFF253531),
                shape,
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = msg.text,
            color = if (isMine) RivoInk else Color.White,
            fontSize = 13.5.sp,
            fontWeight = if (isMine) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun JamInviteBubble(
    code: String,
    isMine: Boolean,
    onJoin: () -> Unit,
) {
    // Thick teal outer frame on sent Jam Invite matching chat.jpg pixel-for-pixel!
    Box(
        modifier = Modifier
            .widthIn(max = 265.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isMine) RivoTealBright else Color(0xFF11211E))
            .border(
                1.5.dp,
                if (isMine) RivoTealBright else RivoTeal.copy(alpha = 0.6f),
                RoundedCornerShape(16.dp),
            )
            .padding(if (isMine) 10.dp else 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0C1B18))
                .border(1.dp, RivoTeal.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Radio,
                    contentDescription = null,
                    tint = RivoTealBright,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "JAM SESSION INVITE",
                    color = RivoTealBright,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                )
            }
            Text(
                text = code,
                color = Color.White,
                fontSize = 22.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
            )
            Text(
                text = "Tap to join and listen together in sync",
                color = RivoMuted,
                fontSize = 10.5.sp,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(RivoTealBright)
                    .clickable(onClick = onJoin),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "JOIN JAM NOW",
                    color = RivoInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                )
            }
        }
    }
}
