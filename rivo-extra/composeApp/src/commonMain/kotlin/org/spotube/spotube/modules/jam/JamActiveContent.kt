package org.spotube.spotube.modules.jam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import org.spotube.spotube.core.ui.theming.AppIcon
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Check
import compose.icons.feathericons.Copy
import compose.icons.feathericons.Lock
import compose.icons.feathericons.MessageSquare
import compose.icons.feathericons.Music
import compose.icons.feathericons.Pause
import compose.icons.feathericons.Play
import compose.icons.feathericons.Plus
import compose.icons.feathericons.RefreshCw
import compose.icons.feathericons.Share2
import compose.icons.feathericons.SkipBack
import compose.icons.feathericons.SkipForward
import compose.icons.feathericons.Unlock
import org.spotube.millennium.composables.MillenniumDropdownMenu
import org.spotube.millennium.composables.MillenniumDropdownMenuItem
import org.spotube.spotube.core.audioplayer.MediaItem
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxForbidden
import org.spotube.spotube.resources.iconsax.IconsaxUserRemove

@Composable
internal fun JamActiveSessionContent(
    state: JamUiState,
    hostLocked: Boolean,
    onToggleHostLock: () -> Unit,
    currentTrack: MediaItem?,
    isPlaying: Boolean,
    positionSeconds: Long,
    durationSeconds: Long,
    queueItems: List<MediaItem>,
    onQueueItemClick: (Int) -> Unit,
    onCopyCode: () -> Unit,
    onInviteInChat: () -> Unit,
    onSyncAudio: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onAddSong: () -> Unit,
    onLeave: () -> Unit,
    onKick: (String) -> Unit,
    onBan: (String) -> Unit,
    onMenuChange: (String?) -> Unit,
) {
    // 1. Active Jam Room Code Card (exact match to video frames 18–19)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JamCard)
            .border(1.dp, JamCardBorder, RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "ACTIVE JAM ROOM CODE",
            color = JamMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp,
        )
        Text(
            text = state.roomCode.orEmpty(),
            color = JamAmber,
            fontSize = 34.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp,
        )
        Text(
            text = "Share this code with friends to synchronize listening.",
            color = JamMuted,
            fontSize = 11.5.sp,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1D232A))
                    .border(1.dp, JamCardBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onCopyCode),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    imageVector = if (state.codeCopied) FeatherIcons.Check else FeatherIcons.Copy,
                    contentDescription = "Copy Code",
                    tint = if (state.codeCopied) JamTeal else Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (state.codeCopied) "  COPIED" else "  COPY CODE",
                    color = if (state.codeCopied) JamTeal else Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(JamTeal)
                    .clickable(onClick = onSyncAudio),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.RefreshCw,
                    contentDescription = "Sync Audio",
                    tint = JamInk,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "  SYNC AUDIO",
                    color = JamInk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1D232A))
                .border(1.dp, JamTeal.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable(onClick = onInviteInChat),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                imageVector = FeatherIcons.MessageSquare,
                contentDescription = "Invite in Chat",
                tint = JamTeal,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "  INVITE FRIEND IN CHAT",
                color = JamTeal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }

    // 2. Collaborative Control Banner
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (hostLocked) Color(0xFF23190B) else Color(0xFF0C221D))
            .border(
                1.dp,
                if (hostLocked) JamAmber.copy(alpha = 0.45f) else JamTeal.copy(alpha = 0.45f),
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (hostLocked) "Host-Only Control Active" else "Collaborative Control Active",
                color = if (hostLocked) JamAmber else Color(0xFF2DD4BF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (hostLocked) {
                    "Only the host can skip, pause, or queue tracks."
                } else {
                    "Any participant in the room can queue tracks, pause, or skip."
                },
                color = JamMuted,
                fontSize = 10.5.sp,
            )
        }
        Row(
            modifier = Modifier
                .padding(start = 10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (hostLocked) JamAmber else Color(0xFF1ED7B5))
                .clickable(onClick = onToggleHostLock)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppIcon(
                imageVector = if (hostLocked) FeatherIcons.Unlock else FeatherIcons.Lock,
                contentDescription = "Lock Control",
                tint = JamInk,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = if (hostLocked) "Unlock" else "Lock to Host",
                color = JamInk,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }

    // 3. Now Playing Card (real AudioPlayer state!)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JamCard)
            .border(1.dp, JamCardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (isPlaying) "PLAYBACK PLAYING •" else "PLAYBACK PAUSED •",
            color = if (isPlaying) JamTeal else JamAmber,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1B2B27)),
                contentAlignment = Alignment.Center,
            ) {
                val cover = currentTrack?.coverURL.orEmpty()
                if (cover.isNotBlank()) {
                    AsyncImage(
                        model = cover,
                        contentDescription = currentTrack?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    AppIcon(
                        imageVector = FeatherIcons.Music,
                        contentDescription = null,
                        tint = JamTeal,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentTrack?.title?.ifBlank { "No track playing" } ?: "No track playing",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = currentTrack?.artist?.ifBlank { "Unknown Artist" } ?: "Pick a song to sync",
                    color = JamMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Progress Bar
        val fraction = if (durationSeconds > 0) {
            (positionSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF2C343D))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(JamTeal)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatSeconds(positionSeconds), color = JamMuted, fontSize = 10.sp)
                Text(formatSeconds(durationSeconds), color = JamMuted, fontSize = 10.sp)
            }
        }

        // Centered Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkipPrev),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.SkipBack,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(JamTeal)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = if (isPlaying) FeatherIcons.Pause else FeatherIcons.Play,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = JamInk,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkipNext),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.SkipForward,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    // 4. JAM QUEUE Section
    val queueCount = queueItems.size
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "JAM QUEUE ($queueCount)",
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(JamTeal)
                .clickable(onClick = onAddSong)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppIcon(
                imageVector = FeatherIcons.Plus,
                contentDescription = "Add Song",
                tint = JamInk,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = "ADD SONG",
                color = JamInk,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
    if (queueItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(JamCard)
                .border(1.dp, JamCardBorder, RoundedCornerShape(12.dp))
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "JAM QUEUE IS CURRENTLY EMPTY.",
                color = JamMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JamCard)
                .border(1.dp, JamCardBorder, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            queueItems.forEachIndexed { idx, item ->
                val isCurrent = currentTrack != null &&
                    item.title == currentTrack.title &&
                    item.artist == currentTrack.artist
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) Color(0xFF0E2622) else Color(0xFF0C1412))
                        .border(
                            1.dp,
                            if (isCurrent) JamTeal.copy(alpha = 0.6f) else Color(0xFF1A2825),
                            RoundedCornerShape(10.dp),
                        )
                        .clickable { onQueueItemClick(idx) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1B2B27)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (item.coverURL.isNotBlank()) {
                            AsyncImage(
                                model = item.coverURL,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                            )
                        } else {
                            AppIcon(
                                imageVector = FeatherIcons.Music,
                                contentDescription = null,
                                tint = JamTeal,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title.ifBlank { "Untitled Track" },
                            color = if (isCurrent) JamTeal else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.artist.ifBlank { "Unknown Artist" },
                            color = JamMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(JamTeal)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "NOW",
                                color = JamInk,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    } else {
                        Text(
                            text = "${idx + 1}",
                            color = JamMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }

    // 5. LISTENERS IN ROOM Section (wrapped in single card matching jam.jpg!)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JamCard)
            .border(1.dp, JamCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "LISTENERS IN ROOM (${state.participants.size})",
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
        )
        state.participants.forEach { participant ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0C1412))
                    .border(1.dp, Color(0xFF1A2825), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (participant.isHost) JamTeal.copy(alpha = 0.2f) else Color(0xFF1E2B28))
                        .border(1.dp, if (participant.isHost) JamTeal else JamCardBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = participant.initial,
                        color = if (participant.isHost) JamTeal else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                Text(
                    text = participant.displayName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (participant.isHost) Color(0xFF1ED7B5)
                            else Color(0xFF1F2D2A)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (participant.isHost) "HOST" else "GUEST",
                        color = if (participant.isHost) JamInk else JamMuted,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                if (participant.canModerate) {
                    MillenniumDropdownMenu(
                        expanded = participant.menuExpanded,
                        onExpandedChange = { expanded -> onMenuChange(if (expanded) participant.id else null) },
                        anchor = {
                            Text(
                                text = "•••",
                                color = JamMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { onMenuChange(participant.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    ) {
                        MillenniumDropdownMenuItem(
                            label = "Remove",
                            icon = Iconsax.IconsaxUserRemove,
                            onClick = { onKick(participant.id) },
                        )
                        MillenniumDropdownMenuItem(
                            label = "Ban",
                            icon = Iconsax.IconsaxForbidden,
                            destructive = true,
                            onClick = { onBan(participant.id) },
                        )
                    }
                }
            }
        }
    }

    // 6. Full-width red-bordered LEAVE JAM ROOM button (matching jam.jpg!)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF221012))
            .border(1.4.dp, Color(0xFFDC2626), RoundedCornerShape(12.dp))
            .clickable(enabled = !state.isLeaving, onClick = onLeave),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (state.isLeaving) "LEAVING..." else "LEAVE JAM ROOM",
            color = Color(0xFFF87171),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
        )
    }
}

private fun formatSeconds(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val min = safe / 60
    val sec = safe % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}
