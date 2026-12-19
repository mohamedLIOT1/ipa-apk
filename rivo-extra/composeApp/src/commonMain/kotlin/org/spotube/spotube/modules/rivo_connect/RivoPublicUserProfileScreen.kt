package org.spotube.spotube.modules.rivo_connect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Disc
import compose.icons.feathericons.MessageSquare
import compose.icons.feathericons.UserCheck
import compose.icons.feathericons.UserPlus
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoConnectService
import org.spotube.spotube.core.rivo.RivoUserDto
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

@Composable
fun RivoPublicUserProfileScreen(
    userId: String,
    navigationCommands: NavigationCommands,
    connectService: RivoConnectService = koinInject(),
    connectViewModel: RivoConnectViewModel = koinViewModel(),
) {
    var user by remember(userId) { mutableStateOf<RivoUserDto?>(null) }
    var isLoading by remember(userId) { mutableStateOf(true) }
    var isFollowBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val bottomInset = LocalAppShellBottomInset.current

    LaunchedEffect(userId) {
        isLoading = true
        user = connectService.fetchUserProfile(userId)
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RivoScreenBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoHeaderBg)
                .padding(
                    top = statusInsets.calculateTopPadding() + 10.dp,
                    bottom = 12.dp,
                    start = 12.dp,
                    end = 14.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF142421))
                    .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                    .clickable { navigationCommands.pop() },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.ArrowLeft,
                    contentDescription = "Back",
                    tint = RivoTealBright,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = user?.name?.ifBlank { "Rivo Listener" } ?: "User Profile",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val profile = user
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Loading profile...", color = RivoMuted, fontSize = 13.sp)
            }
        } else if (profile == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "User profile not found", color = RivoMuted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = bottomInset + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(RivoCardBg)
                            .border(1.dp, RivoBorder, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RivoAvatar(
                                name = profile.name,
                                avatarUrl = profile.resolvedAvatar,
                                size = 60.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = profile.name.ifBlank { "Rivo Listener" },
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (profile.bio.isNotBlank()) {
                                    Text(
                                        text = profile.bio,
                                        color = RivoMuted,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${profile.followersCount} Followers • ${profile.followingCount} Following",
                                    color = RivoTealBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (profile.isFollowing) Color(0xFF15221F) else RivoTeal)
                                    .border(1.dp, if (profile.isFollowing) RivoBorder else RivoTeal, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isFollowBusy) {
                                        scope.launch {
                                            isFollowBusy = true
                                            val next = connectService.toggleFollowUser(profile.resolvedId, profile.isFollowing)
                                            if (next != null) {
                                                val delta = if (next) 1 else -1
                                                user = profile.copy(
                                                    isFollowing = next,
                                                    followersCount = (profile.followersCount + delta).coerceAtLeast(0),
                                                )
                                            }
                                            isFollowBusy = false
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AppIcon(
                                        imageVector = if (profile.isFollowing) FeatherIcons.UserCheck else FeatherIcons.UserPlus,
                                        contentDescription = null,
                                        tint = if (profile.isFollowing) RivoTealBright else RivoInk,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (profile.isFollowing) "Following" else "Follow",
                                        color = if (profile.isFollowing) RivoTealBright else RivoInk,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF15221F))
                                    .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        connectViewModel.openChat(profile)
                                        navigationCommands.navigateTo(Routes.RivoChat)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AppIcon(
                                        imageVector = FeatherIcons.MessageSquare,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Message",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                if (profile.playlists.isNotEmpty()) {
                    item {
                        Text(
                            text = "PUBLIC PLAYLISTS",
                            color = RivoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    items(profile.playlists, key = { it.resolvedId.ifBlank { it.name } }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(RivoCardBg)
                                .border(1.dp, RivoBorder, RoundedCornerShape(12.dp))
                                .clickable(enabled = playlist.resolvedId.isNotBlank()) {
                                    navigationCommands.navigateTo(Routes.RivoPlaylist(playlist.resolvedId))
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppIcon(
                                imageVector = FeatherIcons.Disc,
                                contentDescription = null,
                                tint = RivoTealBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${playlist.resolvedTrackCount} tracks",
                                    color = RivoMuted,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
