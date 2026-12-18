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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Activity
import compose.icons.feathericons.Award
import compose.icons.feathericons.CheckCircle
import compose.icons.feathericons.Clock
import compose.icons.feathericons.Heart
import compose.icons.feathericons.RefreshCw
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.rivo.RivoLeaderboardEntryDto
import org.spotube.spotube.core.ui.component.RivoTopBar
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

@Composable
fun RivoListeningStatsScreen(
    navigationCommands: NavigationCommands,
    viewModel: RivoConnectViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bottomInset = LocalAppShellBottomInset.current
    var showAllTime by remember { mutableStateOf(false) }

    val lb = state.leaderboard
    val entries = if (showAllTime) lb.allTimeLeaderboard else lb.weeklyLeaderboard
    val meEntry = entries.firstOrNull { it.isCurrentUser || (state.userId.isNotBlank() && it.id == state.userId) }
    val weeklyMinutes = meEntry?.weeklyMinutes ?: (state.weeklyListeningSeconds / 60L)
    val totalMinutes = meEntry?.totalMinutes ?: (state.totalListeningSeconds / 60L)
    val myRank = meEntry?.rank?.takeIf { it > 0 }?.let { "#$it" } ?: "—"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RivoScreenBg)
    ) {
        RivoTopBar(navigationCommands = navigationCommands)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row (exact match to stats.jpg)
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "LISTENING STATS",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                        )
                        Text(
                            text = "REAL-TIME PLATFORM ACTIVITY",
                            color = RivoTeal,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(RivoTealBright)
                            .clickable { viewModel.refreshLeaderboard() }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        AppIcon(
                            imageVector = FeatherIcons.RefreshCw,
                            contentDescription = "Update",
                            tint = RivoInk,
                            modifier = Modifier.size(12.dp),
                        )
                        Text("UPDATE", color = RivoInk, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            // Gold-bordered Hero Rank Card (exact match to stats.jpg!)
            if (state.isLoggedIn) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1A1508))
                            .border(1.4.dp, RivoAmber, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(RivoAmber)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "TOP LISTENER • $myRank",
                                    color = RivoInk,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            if (lb.currentWeek.isNotBlank()) {
                                Text(lb.currentWeek, color = RivoMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RivoAvatar(
                                name = state.userName,
                                avatarUrl = state.userAvatar,
                                size = 50.dp,
                                borderColor = RivoAmber,
                                borderWidth = 1.6.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = state.userName.ifBlank { "Listener" },
                                        color = Color.White,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                    if (state.isVerified) {
                                        AppIcon(
                                            imageVector = FeatherIcons.CheckCircle,
                                            contentDescription = null,
                                            tint = RivoTealBright,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "$weeklyMinutes MINUTES LISTENED",
                                    color = RivoAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                val topText = state.topTrack?.title?.takeIf { it.isNotBlank() }
                                    ?: meEntry?.topSong?.takeIf { it.isNotBlank() }
                                if (topText != null) {
                                    Text(
                                        text = "Top song: $topText",
                                        color = RivoMuted,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 Stats Grid (exact match to stats.jpg)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatsMetricCard(
                            label = "WEEKLY TIME",
                            value = formatMinutes(weeklyMinutes),
                            accent = RivoTealBright,
                            icon = FeatherIcons.Clock,
                            modifier = Modifier.weight(1f),
                        )
                        StatsMetricCard(
                            label = "TOTAL TIME",
                            value = formatMinutes(totalMinutes),
                            accent = Color(0xFF10B981),
                            icon = FeatherIcons.Activity,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatsMetricCard(
                            label = "COMMUNITY RANK",
                            value = myRank,
                            accent = RivoAmber,
                            icon = FeatherIcons.Award,
                            modifier = Modifier.weight(1f),
                        )
                        StatsMetricCard(
                            label = "SAVED TRACKS",
                            value = "${state.likedSongsCount} SONGS",
                            accent = RivoRed,
                            icon = FeatherIcons.Heart,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // WEEKLY | ALL-TIME Toggle (exact match to stats.jpg)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(RivoCardBg)
                        .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!showAllTime) Color(0xFF18312B) else Color.Transparent)
                            .clickable { showAllTime = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "WEEKLY",
                            color = if (!showAllTime) RivoTealBright else RivoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showAllTime) Color.White else Color.Transparent)
                            .clickable { showAllTime = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "ALL-TIME",
                            color = if (showAllTime) RivoInk else RivoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showAllTime) "ALL-TIME LEADERBOARD" else "WEEKLY LEADERBOARD",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                    )
                    Text(
                        text = "${entries.size} LISTENERS",
                        color = RivoTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (entries.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RivoCardBg)
                            .border(1.dp, RivoBorder, RoundedCornerShape(12.dp))
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.isLoading) "Loading leaderboard..." else "No listening stats yet.",
                            color = RivoMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
            } else {
                items(entries, key = { "${it.id}-${it.rank}" }) { entry ->
                    LeaderboardRow(entry = entry)
                }
            }

            item { Spacer(Modifier.height(bottomInset + 20.dp)) }
        }
    }
}

@Composable
private fun StatsMetricCard(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(RivoCardBg)
            .border(1.dp, RivoBorder, RoundedCornerShape(13.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = RivoMuted, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            }
        }
        Text(value, color = if (label == "COMMUNITY RANK") RivoAmber else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun LeaderboardRow(entry: RivoLeaderboardEntryDto) {
    val isFirst = entry.rank == 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (isFirst) Color(0xFF0E231F) else RivoCardBg)
            .border(
                if (isFirst) 1.4.dp else 1.dp,
                if (isFirst) RivoTealBright else RivoBorder,
                RoundedCornerShape(13.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (isFirst) RivoAmber else Color(0xFF1A2825)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.rank.toString(),
                color = if (isFirst) RivoInk else RivoMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
        }
        RivoAvatar(name = entry.name, avatarUrl = entry.resolvedAvatar, size = 36.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = entry.name.ifBlank { "Listener" },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.isVerified) {
                    AppIcon(
                        imageVector = FeatherIcons.CheckCircle,
                        contentDescription = null,
                        tint = RivoTealBright,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            if (entry.topSong.isNotBlank()) {
                Text(
                    text = entry.topSong,
                    color = RivoMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = formatMinutes(entry.minutes),
            color = if (isFirst) RivoTealBright else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

private fun formatMinutes(minutes: Long): String {
    val safe = minutes.coerceAtLeast(0L)
    val h = safe / 60
    val m = safe % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
