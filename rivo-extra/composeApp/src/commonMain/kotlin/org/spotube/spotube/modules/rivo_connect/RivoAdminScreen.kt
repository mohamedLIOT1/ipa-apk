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
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Search
import compose.icons.feathericons.Shield
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.rivo.RivoAdminAnalyticsData
import org.spotube.spotube.core.rivo.RivoCatalogService
import org.spotube.spotube.core.rivo.RivoTrackDto
import org.spotube.spotube.core.rivo.RivoUserDto
import org.spotube.spotube.core.ui.component.RivoTopBar
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

private enum class AdminTab { SONGS, ACCOUNTS }

@Composable
fun RivoAdminScreen(
    navigationCommands: NavigationCommands,
    catalogService: RivoCatalogService = koinInject(),
    audioPlayer: AudioPlayerInterface = koinInject(),
) {
    var activeTab by remember { mutableStateOf(AdminTab.SONGS) }
    var analytics by remember { mutableStateOf<RivoAdminAnalyticsData?>(null) }
    var users by remember { mutableStateOf<List<RivoUserDto>>(emptyList()) }
    var tracks by remember { mutableStateOf<List<RivoTrackDto>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val bottomInset = LocalAppShellBottomInset.current

    LaunchedEffect(Unit) {
        loading = true
        analytics = catalogService.fetchAdminAnalytics()
        tracks = catalogService.fetchAdminTracks()
        users = catalogService.fetchAdminUsers()
        loading = false
    }

    val filteredUsers = remember(users, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.name.lowercase().contains(q) || it.email.lowercase().contains(q)
        }
    }
    val filteredTracks = remember(tracks, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RivoScreenBg)
    ) {
        RivoTopBar(navigationCommands = navigationCommands)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.height(2.dp))
            // Header matching Sheet 3 frames 45–48
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Shield,
                    contentDescription = "Admin",
                    tint = RivoTealBright,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = "Admin Control Center",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = "Manage songs, accounts, and platform analytics.",
                        color = RivoMuted,
                        fontSize = 10.5.sp,
                    )
                }
            }

            // Compact Analytics Row
            analytics?.let { data ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdminStatChip("SONGS", "${data.totalTracks}", RivoTealBright, Modifier.weight(1f))
                    AdminStatChip("USERS", "${data.totalUsers}", Color.White, Modifier.weight(1f))
                    AdminStatChip("ONLINE", "${data.onlineNow}", RivoOnlineGreen, Modifier.weight(1f))
                }
            }

            // Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminTabPill(
                    label = "SONGS (${tracks.size})",
                    selected = activeTab == AdminTab.SONGS,
                    onClick = { activeTab = AdminTab.SONGS },
                    modifier = Modifier.weight(1f),
                )
                AdminTabPill(
                    label = "ACCOUNTS (${users.size})",
                    selected = activeTab == AdminTab.ACCOUNTS,
                    onClick = { activeTab = AdminTab.ACCOUNTS },
                    modifier = Modifier.weight(1f),
                )
            }

            // Search box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RivoCardBg)
                    .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppIcon(FeatherIcons.Search, contentDescription = null, tint = RivoMuted, modifier = Modifier.size(14.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (activeTab == AdminTab.SONGS) "Search catalog songs..." else "Search accounts...",
                            color = Color(0xFF647873),
                            fontSize = 12.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                        cursorBrush = SolidColor(RivoTeal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (loading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Loading Admin Portal...", color = RivoMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (activeTab == AdminTab.SONGS) {
                        itemsIndexed(filteredTracks, key = { idx, t -> "${t.resolvedId}-$idx" }) { idx, track ->
                            RivoTrackListRow(
                                track = track,
                                onPlay = {
                                    scope.launch {
                                        playRivoTrackList(audioPlayer, filteredTracks, idx, "Rivo Catalog")
                                    }
                                },
                            )
                        }
                    } else {
                        items(filteredUsers, key = { it.resolvedId.ifBlank { it.email } }) { u ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RivoCardBg)
                                    .border(1.dp, RivoBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RivoAvatar(name = u.name, avatarUrl = u.resolvedAvatar, size = 38.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = u.name.ifBlank { "User" },
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = u.email,
                                        color = RivoMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (u.isAdmin || u.role == "admin") {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(RivoTeal.copy(alpha = 0.2f))
                                            .border(1.dp, RivoTeal, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text("ADMIN", color = RivoTealBright, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(bottomInset + 20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AdminStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(RivoCardBg)
            .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Text(label, color = RivoMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AdminTabPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) RivoTealBright else RivoCardBg)
            .border(1.dp, if (selected) RivoTealBright else RivoBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) RivoInk else RivoMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black,
        )
    }
}
