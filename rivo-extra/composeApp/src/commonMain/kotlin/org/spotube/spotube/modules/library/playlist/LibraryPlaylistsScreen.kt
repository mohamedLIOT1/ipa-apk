/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.library.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Disc
import compose.icons.feathericons.User
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoConnectService
import org.spotube.spotube.core.ui.theming.AppIcon
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.spotube.spotube.modules.library.OfflineLibraryFallback
import org.spotube.spotube.core.ui.component.LikedTracksCard
import org.spotube.spotube.core.ui.component.LocalPlaylistCard
import org.spotube.spotube.core.ui.component.PlaylistCard
import org.spotube.spotube.core.ui.component.cards.PlayableCard
import org.spotube.spotube.modules.library.LibraryMediaCollection
import org.spotube.spotube.modules.library.LibraryOnlineHint
import org.spotube.spotube.modules.library.LibrarySourceFilter
import org.spotube.spotube.modules.library.LibraryState
import org.spotube.spotube.modules.library.LibraryViewMode
import org.spotube.spotube.modules.library.playlist.transfer.PlaylistBulkExportDialog
import org.spotube.spotube.modules.library.playlist.transfer.PlaylistBulkImportDialog
import org.spotube.spotube.modules.library.playlist.transfer.PlaylistImportDialog
import org.spotube.spotube.modules.shell.LocalAppSnackbarHostState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import spotube.composeapp.generated.resources.*

@Composable
fun LibraryPlaylistsScreen(
    modifier: Modifier = Modifier,
    showCreatePlaylist: Boolean = false,
    viewMode: LibraryViewMode = LibraryViewMode.Grid,
    viewModel: LibraryPlaylistsViewModel = koinViewModel(),
    libraryState: LibraryState = koinInject(),
    rivoConnectService: RivoConnectService = koinInject(),
    navigationCommands: NavigationCommands = koinInject(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val rivoProfile by rivoConnectService.profile.collectAsStateWithLifecycle()
    val rivoFollowing by rivoConnectService.followingList.collectAsStateWithLifecycle()
    val rivoPlaylists = rivoProfile?.playlists.orEmpty().filterNot { pl ->
        val n = pl.name.trim().lowercase()
        pl.id.equals("liked", ignoreCase = true) ||
            pl.id.equals("liked-songs", ignoreCase = true) ||
            pl.id.equals("saved_tracks", ignoreCase = true) ||
            n == "liked songs" ||
            n == "liked tracks" ||
            n == "الأغاني المعجب بها" ||
            n == "المفضلة"
    }
    val followedArtists = rivoFollowing.filter { it.isArtist }
    LaunchedEffect(rivoProfile?.resolvedId) {
        if (rivoProfile != null && rivoFollowing.isEmpty()) {
            rivoConnectService.loadSocialList(followers = false)
        }
    }
    val playlistFormState by viewModel.playlistFormState.collectAsStateWithLifecycle()
    val importDialogState by viewModel.importDialogState.collectAsStateWithLifecycle()
    val bulkImportDialogState by viewModel.bulkImportDialogState.collectAsStateWithLifecycle()
    val bulkExportDialogState by viewModel.bulkExportDialogState.collectAsStateWithLifecycle()
    val snackbarHostState = LocalAppSnackbarHostState.current
    val importPicker = rememberFilePickerLauncher(
        type = FileKitType.File(extensions = listOf("m3u8", "m3u", "jspf", "json", "csv")),
        mode = FileKitMode.Multiple()
    ) { files ->
        files?.let(viewModel::onImportFilesPicked)
    }
    val exportDirectoryPicker = rememberDirectoryPickerLauncher { directory ->
        directory?.let(viewModel::exportSelectedPlaylistsToDirectory)
    }
    LaunchedEffect(libraryState) {
        libraryState.importPlaylistRequests.collect { importPicker.launch() }
    }
    LaunchedEffect(libraryState) {
        libraryState.bulkExportPlaylistRequests.collect { viewModel.openBulkExport() }
    }
    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState?.showSnackbar(message)
        }
    }
    val data = state as? LibraryPlaylistsState.Data
    Column(modifier) {
        when (val current = state) {
            is LibraryPlaylistsState.Error -> OfflineLibraryFallback(onRetry = viewModel::refresh)

            else -> {
                Column(Modifier.weight(1f)) {
                    // Local playlists still work without an account; only the online half needs it.
                    if (data?.onlineAvailable == false) {
                        LibraryOnlineHint(
                            stringResource(Res.string.library_online_hint_playlists),
                            Modifier.padding(bottom = 12.dp)
                        )
                    }
                    if (data != null && data.items.isEmpty() &&
                        current !is LibraryPlaylistsState.Data.LoadingMore
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                if (data.query.isNotBlank()) stringResource(
                                    Res.string.library_playlists_no_results,
                                    data.query
                                )
                                else stringResource(
                                    if (data.sourceFilter == LibrarySourceFilter.Local)
                                        Res.string.library_playlists_empty_local
                                    else Res.string.library_playlists_empty
                                )
                            )
                        }
                    } else {
                        LibraryMediaCollection<LibraryPlaylistEntry>(
                            items = data?.items.orEmpty(), itemKey = { it.id }, viewMode = viewMode,
                            loading = current is LibraryPlaylistsState.Loading,
                            loadingMore = current is LibraryPlaylistsState.Data.LoadingMore,
                            onViewportChanged = viewModel::onItemsVisible,
                            header = { _ ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LikedTracksCard(
                                        Modifier.fillMaxWidth(),
                                        listMode = true
                                    )
                                    // Followed Artists circular row matching orig_lib.jpg!
                                    if (followedArtists.isNotEmpty()) {
                                        Text(
                                            text = "FOLLOWED ARTISTS (${followedArtists.size})",
                                            color = Color(0xFF8AA09B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.7.sp,
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            items(followedArtists, key = { "art-${it.resolvedId}" }) { art ->
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier
                                                        .width(72.dp)
                                                        .clickable {
                                                            navigationCommands.navigateTo(Routes.RivoArtist(art.name))
                                                        },
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(62.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFF172724))
                                                            .border(1.5.dp, Color(0xFF17A398), CircleShape),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (art.resolvedAvatar.isNotBlank()) {
                                                            AsyncImage(
                                                                model = art.resolvedAvatar,
                                                                contentDescription = art.name,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                            )
                                                        } else {
                                                            AppIcon(FeatherIcons.User, contentDescription = null, tint = Color(0xFF17A398), modifier = Modifier.size(22.dp))
                                                        }
                                                    }
                                                    Text(
                                                        text = art.name,
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    // 2-Column YOUR RIVO PLAYLISTS Grid with PUB/PRIV badges matching orig_lib.jpg!
                                    if (rivoPlaylists.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "YOUR PLAYLISTS (${rivoPlaylists.size})",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.6.sp,
                                            )
                                            Text(
                                                text = "COLLECTION",
                                                color = Color(0xFF17A398),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black,
                                            )
                                        }
                                        rivoPlaylists.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                pair.forEach { pl ->
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(Color(0xFF111917))
                                                            .border(1.dp, Color(0xFF21312D), RoundedCornerShape(12.dp))
                                                            .clickable {
                                                                navigationCommands.navigateTo(Routes.RivoPlaylist(pl.id))
                                                            }
                                                            .padding(8.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .size(96.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(Color(0xFF172724)),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            if (pl.resolvedCover.isNotBlank()) {
                                                                AsyncImage(
                                                                    model = pl.resolvedCover,
                                                                    contentDescription = pl.name,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                                                                )
                                                            } else {
                                                                AppIcon(
                                                                    imageVector = FeatherIcons.Disc,
                                                                    contentDescription = null,
                                                                    tint = Color(0xFF17A398),
                                                                    modifier = Modifier.size(28.dp),
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = pl.name.ifBlank { "Playlist" },
                                                            color = Color.White,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = "${pl.trackIds.size} TRACKS",
                                                                color = Color(0xFF8AA09B),
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                            )
                                                            Text(
                                                                text = if (pl.isPublic) "PUB" else "PRIV",
                                                                color = if (pl.isPublic) Color(0xFF1ED7B5) else Color(0xFF8AA09B),
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Black,
                                                            )
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) {
                                                    Box(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            itemContent = { item, list ->
                                when (item) {
                                    is LibraryPlaylistEntry.Online -> PlaylistCard(
                                        item.playlist,
                                        Modifier.fillMaxWidth(),
                                        listMode = list
                                    )

                                    is LibraryPlaylistEntry.Local -> LocalPlaylistCard(
                                        item.playlist,
                                        Modifier.fillMaxWidth(),
                                        listMode = list
                                    )
                                }
                            },
                            skeleton = { list ->
                                PlayableCard(
                                    stringResource(Res.string.media_preview_title),
                                    stringResource(Res.string.media_preview_subtitle),
                                    modifier = Modifier.fillMaxWidth(),
                                    listMode = list
                                )
                            }
                        )
                    }
                }
            }
        }
        PlaylistFormSheet(
            visible = showCreatePlaylist,
            formState = playlistFormState,
            onDismiss = viewModel::dismissCreatePlaylist,
            onSubmit = viewModel::createPlaylist,
            onImagePicked = viewModel::onPlaylistFormImagePicked,
            showSourceChoice = true,
            defaultSource = if (data?.onlineAvailable == false) PlaylistFormSource.Local
            else PlaylistFormSource.Online
        )
        PlaylistImportDialog(
            state = importDialogState,
            onlineAvailable = data?.onlineAvailable == true,
            onNameChange = viewModel::updateImportName,
            onDestinationChange = viewModel::updateImportDestination,
            onDismiss = viewModel::dismissImport,
            onConfirm = viewModel::confirmImport
        )
        PlaylistBulkImportDialog(
            state = bulkImportDialogState,
            onlineAvailable = data?.onlineAvailable == true,
            onDestinationChange = viewModel::updateBulkImportDestination,
            onDismiss = viewModel::dismissBulkImport,
            onConfirm = viewModel::confirmBulkImport
        )
        PlaylistBulkExportDialog(
            state = bulkExportDialogState,
            onTogglePlaylist = viewModel::toggleBulkExportPlaylist,
            onToggleAll = viewModel::toggleBulkExportAll,
            onFormatChange = viewModel::updateBulkExportFormat,
            onDismiss = viewModel::dismissBulkExport,
            onConfirmChooseFolder = { exportDirectoryPicker.launch() }
        )
    }
}
