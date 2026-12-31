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
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.CheckCircle
import compose.icons.feathericons.ChevronRight
import compose.icons.feathericons.Disc
import compose.icons.feathericons.Edit2
import compose.icons.feathericons.Eye
import compose.icons.feathericons.EyeOff
import compose.icons.feathericons.LogOut
import compose.icons.feathericons.Play
import compose.icons.feathericons.Radio
import compose.icons.feathericons.Settings
import compose.icons.feathericons.Shield
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoPlaylistDto
import org.spotube.spotube.core.ui.component.RivoTopBar
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

@Composable
fun RivoProfileScreen(
    navigationCommands: NavigationCommands,
    viewModel: RivoConnectViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bottomInset = LocalAppShellBottomInset.current
    var editingBio by remember { mutableStateOf(false) }
    var bioDraft by remember(state.userBio) { mutableStateOf(state.userBio) }
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(state.userName) { mutableStateOf(state.userName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appBackground()
    ) {
        // Real Rivo Top Bar stays visible on Profile (exact match to profile_hero.jpg & profile.jpg!)
        RivoTopBar(navigationCommands = navigationCommands)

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

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Hero Profile Card (matches profile_hero.jpg pixel-for-pixel)
            item {
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RivoCardBg)
                        .border(1.dp, RivoBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Top handle + role pill row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(RivoTeal)
                            )
                            Text(
                                text = "@${state.userName.ifBlank { "listener" }}",
                                color = RivoMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0E211D))
                                .border(1.dp, RivoTeal.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = state.userRole,
                                color = RivoTeal,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                            )
                        }
                    }

                    // Identity Row: Square Rounded Avatar + Name + Email + Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        RivoAvatar(
                            name = state.userName,
                            avatarUrl = state.userAvatar,
                            size = 68.dp,
                            cornerRadius = 14.dp,
                            borderColor = RivoTeal,
                            borderWidth = 1.6.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (editingName) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    BasicTextField(
                                        value = nameDraft,
                                        onValueChange = { nameDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        cursorBrush = SolidColor(RivoTeal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(RivoCardInnerBg)
                                            .border(1.dp, RivoTeal, RoundedCornerShape(7.dp))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                    Text(
                                        text = "Save",
                                        color = RivoTeal,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.clickable {
                                            if (nameDraft.isNotBlank()) viewModel.updateName(nameDraft)
                                            editingName = false
                                        },
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = state.userName.ifBlank { "Rivo Listener" },
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (state.isVerified) {
                                        AppIcon(
                                            imageVector = FeatherIcons.CheckCircle,
                                            contentDescription = "Verified",
                                            tint = RivoTealBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    AppIcon(
                                        imageVector = FeatherIcons.Edit2,
                                        contentDescription = "Edit Name",
                                        tint = RivoMuted,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clickable {
                                                nameDraft = state.userName
                                                editingName = true
                                            },
                                    )
                                }
                            }

                            if (state.userEmail.isNotBlank()) {
                                Text(
                                    text = state.userEmail,
                                    color = RivoMuted,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 3.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(RivoTeal)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (state.isAdmin) "ADMIN" else "EXTRA",
                                        color = RivoInk,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                                if (state.userId.isNotBlank()) {
                                    Text(
                                        text = "ID: #${state.userId.takeLast(6).uppercase()}",
                                        color = RivoMuted,
                                        fontSize = 10.sp,
                                    )
                                }
                                Text(
                                    text = "${state.playlistsCount} Playlists",
                                    color = RivoTeal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // 3 Clean Stat Boxes (removed regular Rivo's Liked Songs counter to avoid duplicate/mismatch with Rivo Extra)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileStatTile("${state.playlistsCount}", "Playlists", Color.White, Modifier.weight(1f)) {
                            navigationCommands.navigateTo(Routes.Library)
                        }
                        ProfileStatTile("${state.followersCount}", "Followers", RivoTealBright, Modifier.weight(1f)) {
                            viewModel.openSocialDialog(followers = true)
                        }
                        ProfileStatTile("${state.followingCount}", "Following", RivoTealBright, Modifier.weight(1f)) {
                            viewModel.openSocialDialog(followers = false)
                        }
                    }

                    // // BIO & ABOUT Box with real Edit Bio -> POST /api/auth/update-profile
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RivoCardInnerBg)
                            .border(1.dp, Color(0xFF1A2825), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "// BIO & ABOUT:",
                                color = RivoTeal,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable {
                                    if (editingBio) {
                                        viewModel.updateBio(bioDraft)
                                        editingBio = false
                                    } else {
                                        bioDraft = state.userBio
                                        editingBio = true
                                    }
                                },
                            ) {
                                AppIcon(
                                    imageVector = FeatherIcons.Edit2,
                                    contentDescription = "Edit Bio",
                                    tint = RivoTealBright,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = if (editingBio) "Save" else "Edit Bio",
                                    color = RivoTealBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        if (editingBio) {
                            BasicTextField(
                                value = bioDraft,
                                onValueChange = { bioDraft = it },
                                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                cursorBrush = SolidColor(RivoTeal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RivoCardBg)
                                    .border(1.dp, RivoTeal, RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                            )
                        } else {
                            Text(
                                text = state.userBio.ifBlank { "No bio written yet. Click \"Edit Bio\" to add one." },
                                color = if (state.userBio.isBlank()) RivoMuted else Color(0xFFE2ECE9),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            // 2. Indigo Discord Rich Presence Card (exact match to profile_hero.jpg)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RivoDiscordBg)
                        .border(1.2.dp, RivoDiscordBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF5865F2)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                imageVector = FeatherIcons.Radio,
                                contentDescription = "Discord",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "DISCORD RICH PRESENCE",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                            )
                            Text(
                                text = if (state.discordStatus.linked) {
                                    "@${state.discordStatus.username} • Live sync active"
                                } else {
                                    "Link Discord to show live playing status"
                                },
                                color = RivoDiscordSub,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (state.discordSyncEnabled) Color(0xFF172554)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    1.dp,
                                    if (state.discordSyncEnabled) RivoTealBright.copy(alpha = 0.6f)
                                    else RivoDiscordBorder,
                                    RoundedCornerShape(7.dp),
                                )
                                .clickable { viewModel.setDiscordSync(!state.discordSyncEnabled) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (state.discordSyncEnabled) "• SYNC ON" else "SYNC OFF",
                                color = if (state.discordSyncEnabled) RivoTealBright else RivoDiscordSub,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                    Text(
                        text = "Songs playing on this device automatically sync to your Discord profile activity.",
                        color = RivoDiscordSub.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                    )
                    if (!state.discordStatus.linked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.discordStatus.linkCode.takeIf { it.isNotBlank() }
                                    ?.let { "Link Code: $it" } ?: "Generate a link code",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(RivoDiscordBorder)
                                    .clickable { viewModel.generateDiscordLinkCode() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text("GET CODE", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }

            // 3. Your Playlists (filter out regular Rivo's Liked Songs playlist so it doesn't duplicate Rivo Extra's)
            val visiblePlaylists = state.userPlaylists.filterNot { pl ->
                val n = pl.name.trim().lowercase()
                pl.id.equals("liked", ignoreCase = true) ||
                    pl.id.equals("liked-songs", ignoreCase = true) ||
                    pl.id.equals("saved_tracks", ignoreCase = true) ||
                    n == "liked songs" ||
                    n == "liked tracks" ||
                    n == "الأغاني المعجب بها" ||
                    n == "المفضلة"
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppIcon(
                            imageVector = FeatherIcons.Disc,
                            contentDescription = null,
                            tint = RivoTeal,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Your Playlists (${visiblePlaylists.size})",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Text(
                        text = "TAP EYE FOR PUBLIC / PRIVATE",
                        color = RivoMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                    )
                }
            }

            if (visiblePlaylists.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RivoCardBg)
                            .border(1.dp, RivoBorder, RoundedCornerShape(12.dp))
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No playlists in your Rivo account yet.", color = RivoMuted, fontSize = 12.sp)
                    }
                }
            } else {
                items(visiblePlaylists, key = { it.id.ifBlank { it.name } }) { pl ->
                    RivoAccountPlaylistRow(
                        playlist = pl,
                        onToggleVisibility = { viewModel.togglePlaylistVisibility(pl.id) },
                        onOpen = { navigationCommands.navigateTo(Routes.RivoPlaylist(pl.id)) },
                    )
                }
            }

            // 3b. Admin Portal Card (shown for ADMIN accounts, matches Rivo video!)
            if (state.isAdmin) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E1013))
                            .border(1.2.dp, RivoRed.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .clickable { navigationCommands.navigateTo(Routes.RivoAdmin) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RivoRed.copy(alpha = 0.18f))
                                .border(1.dp, RivoRed.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                imageVector = FeatherIcons.Shield,
                                contentDescription = "Admin Portal",
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("Admin Portal", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text("Manage songs, accounts & analytics", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                        }
                        AppIcon(
                            imageVector = FeatherIcons.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // 4. Settings Shortcut Card (exact match to profile.jpg!)
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RivoCardBg)
                        .border(1.dp, RivoBorder, RoundedCornerShape(14.dp))
                        .clickable { navigationCommands.navigateTo(Routes.Settings) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF172522))
                            .border(1.dp, RivoBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            imageVector = FeatherIcons.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFFB5C7C2),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Settings", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text("Audio buffer, theme & account", color = RivoMuted, fontSize = 11.sp)
                    }
                    AppIcon(
                        imageVector = FeatherIcons.ChevronRight,
                        contentDescription = null,
                        tint = RivoMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // 5. Full-width red-bordered Log Out button (exact match to profile.jpg!)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF231013))
                        .border(1.2.dp, RivoRed.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        .clickable { viewModel.logout() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.LogOut,
                        contentDescription = "Log Out",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "  Log Out",
                        color = Color(0xFFF87171),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(bottomInset + 20.dp))
            }
        }
    }

    if (state.socialDialog != RivoSocialDialog.NONE) {
        val isFollowers = state.socialDialog == RivoSocialDialog.FOLLOWERS
        RivoSocialListModal(
            title = if (isFollowers) "Followers" else "Following",
            users = if (isFollowers) state.followersList else state.followingList,
            isLoading = state.isSocialLoading,
            emptyText = if (isFollowers) "No followers yet." else "Not following anyone yet.",
            onDismiss = viewModel::closeSocialDialog,
            onUserClick = { user ->
                viewModel.closeSocialDialog()
                if (user.isArtist) {
                    navigationCommands.navigateTo(Routes.RivoArtist(user.name))
                } else {
                    viewModel.openChat(user)
                    navigationCommands.navigateTo(Routes.RivoChat)
                }
            },
        )
    }
}

@Composable
private fun ProfileStatTile(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(RivoCardInnerBg)
            .border(1.dp, Color(0xFF1A2825), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = value, color = valueColor, fontSize = 17.sp, fontWeight = FontWeight.Black)
        Text(text = label, color = RivoMuted, fontSize = 9.5.sp)
    }
}

@Composable
private fun RivoAccountPlaylistRow(
    playlist: RivoPlaylistDto,
    onToggleVisibility: () -> Unit,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RivoCardBg)
            .border(1.dp, Color(0xFF1A2825), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF1D232A)),
            contentAlignment = Alignment.Center,
        ) {
            if (playlist.resolvedCover.isNotBlank()) {
                AsyncImage(
                    model = playlist.resolvedCover,
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)),
                )
            } else {
                AppIcon(
                    imageVector = FeatherIcons.Disc,
                    contentDescription = null,
                    tint = RivoTeal,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = playlist.name.ifBlank { "Playlist" },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val visLabel = if (playlist.isPublic) "Public" else "Private"
            Text(
                text = "${playlist.trackIds.size} Tracks • $visLabel",
                color = RivoMuted,
                fontSize = 10.5.sp,
            )
        }
        // Eye Toggle Button (exact match to profile.jpg!)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (playlist.isPublic) Color(0xFF102420) else Color(0xFF161E1C))
                .border(
                    1.dp,
                    if (playlist.isPublic) RivoTeal.copy(alpha = 0.55f) else RivoBorder,
                    RoundedCornerShape(8.dp),
                )
                .clickable(onClick = onToggleVisibility),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                imageVector = if (playlist.isPublic) FeatherIcons.Eye else FeatherIcons.EyeOff,
                contentDescription = if (playlist.isPublic) "Public" else "Private",
                tint = if (playlist.isPublic) RivoTealBright else RivoMuted,
                modifier = Modifier.size(15.dp),
            )
        }
        // Square Rounded Teal Play Button (exact match to profile.jpg!)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(RivoTealBright),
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
