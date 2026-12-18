package org.spotube.spotube.modules.rivo_connect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import compose.icons.feathericons.X
import org.spotube.spotube.core.rivo.RivoChatMessageDto
import org.spotube.spotube.core.rivo.RivoUserDto
import org.spotube.spotube.core.ui.theming.AppIcon

private val JamCodeRegex = Regex("JAM-[A-Z0-9]{4,8}")

@Composable
internal fun RivoChatThreadContent(
    targetUser: RivoUserDto,
    myUserId: String,
    messages: List<RivoChatMessageDto>,
    activeJamCode: String?,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onSendMessage: (String) -> Unit,
    onJamButtonClick: () -> Unit,
    onJoinJamCode: (String) -> Unit,
) {
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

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
            items(messages, key = { it.id.ifBlank { "${it.sender}-${it.createdAt}-${it.text}" } }) { msg ->
                val isMine = msg.sender == myUserId
                val jamCode = JamCodeRegex.find(msg.text.uppercase())?.value
                val timeLabel = msg.createdAt.takeIf { it.length >= 16 }?.substring(11, 16).orEmpty()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                    // Timestamp & Seen row BELOW bubble (exact match to chat.jpg!)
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

        // Bottom Composer Bar (exact match to chat.jpg: Radio button + Input + Send square!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoHeaderBg)
                .padding(horizontal = 10.dp, vertical = 10.dp),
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
