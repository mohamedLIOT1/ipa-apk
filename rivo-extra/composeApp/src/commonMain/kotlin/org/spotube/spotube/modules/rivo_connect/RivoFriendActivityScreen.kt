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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import org.spotube.spotube.core.ui.theming.AppIcon
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.CheckCircle
import compose.icons.feathericons.Music
import compose.icons.feathericons.Play
import compose.icons.feathericons.RefreshCw
import compose.icons.feathericons.Search
import compose.icons.feathericons.Users
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoFriendActivityDto
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

@Composable
fun RivoFriendActivityScreen(
    navigationCommands: NavigationCommands,
    viewModel: RivoConnectViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bottomInset = LocalAppShellBottomInset.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(state.friendsActivity, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.friendsActivity
        else state.friendsActivity.filter {
            it.name.lowercase().contains(q) ||
                it.currentListening?.title?.lowercase()?.contains(q) == true ||
                it.currentListening?.artist?.lowercase()?.contains(q) == true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RivoScreenBg)
    ) {
        RivoModalHeader(
            icon = FeatherIcons.Users,
            title = "FRIEND ACTIVITY",
            subtitle = "COMMUNITY RADAR",
            onClose = { navigationCommands.pop() },
            trailingAction = {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF162220))
                        .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                        .clickable { viewModel.refreshFriendsActivity() },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.RefreshCw,
                        contentDescription = "Refresh",
                        tint = RivoTeal,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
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

        // Search friends or tracks box (exact match to video Sheet 2 frames 22–23)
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
                        text = "Search friends or tracks...",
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

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.isLoading) "Loading community activity..." else "No friends activity right now.",
                    color = RivoMuted,
                    fontSize = 13.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.resolvedId.ifBlank { it.name } }) { friend ->
                    FriendActivityRadarCard(
                        friend = friend,
                        onPlayClick = { navigationCommands.navigateTo(Routes.Search) },
                    )
                }
                item { Spacer(Modifier.height(bottomInset + 16.dp)) }
            }
        }
    }
}

@Composable
private fun FriendActivityRadarCard(
    friend: RivoFriendActivityDto,
    onPlayClick: () -> Unit,
) {
    val track = friend.currentListening
    val isLiveNow = friend.isLive || (friend.isOnline && track?.isPlaying == true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RivoCardBg)
            .border(1.dp, RivoBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RivoAvatar(
                name = friend.name,
                avatarUrl = friend.resolvedAvatar,
                size = 38.dp,
                showOnlineDot = true,
                isOnline = friend.isOnline || isLiveNow,
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = friend.name.ifBlank { "Listener" },
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (friend.isVerified) {
                    AppIcon(
                        imageVector = FeatherIcons.CheckCircle,
                        contentDescription = "Verified",
                        tint = RivoTeal,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            if (isLiveNow) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(RivoTeal.copy(alpha = 0.16f))
                        .border(1.dp, RivoTeal.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "LIVE",
                        color = RivoTeal,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF162320))
                        .border(1.dp, RivoBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = friend.lastActive.ifBlank { "Recently" },
                        color = RivoMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Inner dark LAST PLAYED / LISTENING NOW card with album cover thumbnail (exact match to friends.jpg!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(RivoCardInnerBg)
                .border(1.dp, Color(0xFF1A2825), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF172724)),
                contentAlignment = Alignment.Center,
            ) {
                val cover = track?.resolvedCover.orEmpty()
                if (cover.isNotBlank()) {
                    AsyncImage(
                        model = cover,
                        contentDescription = track?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)),
                    )
                } else {
                    AppIcon(
                        imageVector = FeatherIcons.Music,
                        contentDescription = null,
                        tint = RivoTeal,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isLiveNow) "LISTENING NOW" else "LAST PLAYED",
                    color = if (isLiveNow) RivoTeal else Color(0xFF6B7F7A),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp,
                )
                Text(
                    text = track?.title?.ifBlank { "No track yet" } ?: "Idle",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!track?.artist.isNullOrBlank()) {
                    Text(
                        text = track!!.artist,
                        color = RivoMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (track != null && track.title.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(RivoTeal)
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.Play,
                        contentDescription = "Play",
                        tint = RivoInk,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
