/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.playlist


import androidx.compose.ui.Alignment
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import compose.icons.feathericons.AlertCircle
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Trash2

import com.composeunstyled.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import compose.icons.FeatherIcons
import compose.icons.feathericons.Download
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import kotlinx.coroutines.flow.map
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.jam.JamRole
import org.spotube.spotube.core.jam.JamRoomService
import org.koin.compose.koinInject
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.component.CollectionView
import org.spotube.spotube.modules.library.playlist.AddToPlaylistPicker
import org.spotube.spotube.modules.library.playlist.PlaylistFormData
import org.spotube.spotube.modules.library.playlist.PlaylistFormSheet
import org.spotube.spotube.modules.library.playlist.transfer.PlaylistExportDialog
import org.spotube.spotube.modules.library.playlist.transfer.PlaylistTransferFormat
import org.spotube.spotube.modules.shell.LocalAppSnackbarHostState
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxAddSquare
import org.jetbrains.compose.resources.stringResource
import spotube.composeapp.generated.resources.*

@Composable
fun PlaylistScreen(
    playlistId: String,
    viewModel: PlaylistViewModel,
    audioPlayerQueue: AudioPlayerQueue,
    audioPlayer: AudioPlayerInterface,
    navigationCommands: NavigationCommands
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackUiState by viewModel.playbackUiState.collectAsStateWithLifecycle()
    val jamRoomService: JamRoomService = koinInject()
    val jamActive by jamRoomService.role.map { it != null }
        .collectAsStateWithLifecycle(initialValue = false)
    val isJamGuest by jamRoomService.role.map { it == JamRole.Guest }
        .collectAsStateWithLifecycle(initialValue = false)
    val currentCollectionEntry by audioPlayerQueue.currentCollectionEntryFlow.collectAsStateWithLifecycle()
    val playerState by audioPlayer.playerStateFlow.collectAsStateWithLifecycle()
    val savedPlaylistIds by viewModel.savedPlaylistIds.collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val trackOptionsContext by viewModel.trackOptionsContext.collectAsStateWithLifecycle()
    val showAddToPlaylistPicker by viewModel.showAddToPlaylistPicker.collectAsStateWithLifecycle()
    val editPlaylistFormState by viewModel.editPlaylistFormState.collectAsStateWithLifecycle()
    val showExportDialog by viewModel.showExportDialog.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val snackbarHostState = LocalAppSnackbarHostState.current
    var showAddTracksDialog by remember { mutableStateOf(false) }
    val fileSaver = rememberFileSaverLauncher(
        dialogSettings = FileKitDialogSettings.createDefault(),
        onResult = viewModel::onExportFileSelected
    )
    LaunchedEffect(viewModel) {
        viewModel.exportSaveRequests.collect { request ->
            fileSaver.launch(
                suggestedName = request.suggestedName,
                defaultExtension = request.extension
            )
        }
    }
    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState?.showSnackbar(message)
        }
    }

    val dataState = state as? PlaylistScreenState.Data
    val playlist = dataState?.playlist
    val owner = playlist?.owner
    val ownerName = owner?.displayName ?: owner?.username ?: stringResource(Res.string.playlist_owner_unknown)
    val ownerImageURL = owner?.thumbnails?.firstOrNull()?.url
    val isOwner = currentUserId != null && playlist?.owner?.id == currentUserId
    val artworkUrl = playlist?.thumbnails?.firstOrNull()?.url.orEmpty()
    val isPlaying = currentCollectionEntry?.id == playlistId &&
        playerState == PlayerState.PLAYING

    val errorState = state as? PlaylistScreenState.Error
    val errorMessage = errorState?.message
    val isLoading = state is PlaylistScreenState.Loading && (dataState == null || dataState.tracks.isEmpty())
    val isRemoving by viewModel.isRemoving.collectAsStateWithLifecycle()

    if (errorState != null && (errorState.isUnavailable || savedPlaylistIds.contains(playlistId))) {
        val isSaved = savedPlaylistIds.contains(playlistId)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MillenniumIconButton(
                    onClick = { navigationCommands.pop() },
                    style = MillenniumIconButtonStyle.Quiet,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.ArrowLeft,
                        contentDescription = "Back",
                    )
                }
            }
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.AlertCircle,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = if (errorState.isUnavailable) "Playlist Unavailable" else "Couldn't Load Playlist",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = errorState.message,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    if (isSaved || errorState.isUnavailable) {
                        MillenniumButton(
                            enabled = !isRemoving,
                            onClick = {
                                viewModel.removeUnavailableFromLibrary {
                                    navigationCommands.pop()
                                }
                            },
                            style = MillenniumButtonStyle.Primary,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppIcon(
                                    imageVector = FeatherIcons.Trash2,
                                    contentDescription = null,
                                )
                                Text(if (isRemoving) "Removing..." else "Remove from Library")
                            }
                        }
                    }
                    MillenniumButton(
                        enabled = !isRemoving,
                        onClick = { viewModel.refresh() },
                        style = MillenniumButtonStyle.Secondary,
                    ) {
                        Text("Retry")
                    }
                }
            }
        }
        return
    }

    val footerContent: (@Composable () -> Unit)? = if (isOwner && dataState != null) {
        {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center) {
                MillenniumButton(
                    onClick = { showAddTracksDialog = true },
                    style = MillenniumButtonStyle.Secondary) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppIcon(
                            imageVector = Iconsax.IconsaxAddSquare,
                            contentDescription = null)
                        Text(stringResource(Res.string.playlist_add_tracks_button))
                    }
                }
            }
        }
    } else null

    CollectionView(
        isPlayLoading = playbackUiState.isPlayLoading,
        isShuffleLoading = playbackUiState.isShuffleLoading,
        isAddToQueueLoading = playbackUiState.isAddToQueueLoading,
        title = playlist?.title ?: stringResource(Res.string.playlist_loading_title),
        description = playlist?.description.orEmpty(),
        imageURL = artworkUrl,
        ownerName = ownerName,
        ownerImageURL = ownerImageURL,
        onOwnerClick = {},
        onPlay = viewModel::playPlaylist,
        onShufflePlay = viewModel::shufflePlayPlaylist,
        onAddToQueue = viewModel::addPlaylistToQueue,
        isPlaying = isPlaying,
        isFollowing = savedPlaylistIds.contains(playlistId),
        isFollowLoading = dataState?.isSaving == true,
        onFollowClick = viewModel::toggleSavedPlaylist,
        showFollowButton = playlistId != "saved_tracks",
        onEdit = if (isOwner) viewModel::showEditPlaylist else null,
        extraActions = if (dataState != null && dataState.tracks.isNotEmpty()) {
            {
                MillenniumIconButton(
                    onClick = viewModel::showExportDialog,
                    style = MillenniumIconButtonStyle.Quiet
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.Download,
                        contentDescription = stringResource(Res.string.playlist_transfer_export_action)
                    )
                }
            }
        } else null,
        isLoading = isLoading,
        error = errorMessage,
        onRetry = { viewModel.refresh() },
        tracks = dataState?.tracks ?: emptyList(),
        hasMore = dataState?.nextPagination != null,
        isLoadingNextPage = state is PlaylistScreenState.Data.LoadingMore,
        currentTrackId = trackOptionsContext.currentTrackId,
        isCurrentTrackPlaying = playerState == PlayerState.PLAYING,
        onTrackClick = viewModel::playPlaylistFromTrack,
        onLoadNextPage = viewModel::loadNextTracksPage,
        onArtistClick = { navigationCommands.navigateTo(Routes.Artist(it.id)) },
        onAlbumClick = { navigationCommands.navigateTo(Routes.Album(it.id)) },
        onTrackOptionsAction = viewModel::handleTrackOptionsAction,
        trackOptionsState = trackOptionsContext::stateFor,
        onBulkDownload = viewModel::downloadTracks,
        onBulkAddToQueue = viewModel::addTracksToQueue,
        onBulkPlayNext = viewModel::playTracksNext,
        onBulkAddToPlaylist = viewModel::showAddToPlaylistPicker,
        onBulkAddToJam = viewModel::addTracksToJam,
        isInJam = jamActive,
        isJamGuest = isJamGuest,
        onAddToJam = viewModel::addTracksToJam,
        footerContent = footerContent,
        trailingContent = {
            val loadedPlaylist = (dataState as? PlaylistScreenState.Data.Loaded)?.playlist
            PlaylistFormSheet(
                visible = editPlaylistFormState.isVisible,
                formState = editPlaylistFormState,
                onDismiss = viewModel::dismissEditPlaylist,
                onImagePicked = viewModel::onEditPlaylistImagePicked,
                isEditing = true,
                initialData = loadedPlaylist?.let {
                    PlaylistFormData(
                        name = it.title,
                        description = it.description.orEmpty(),
                        isPublic = true,
                        isCollaborating = false,
                        imagePreviewUrl = it.thumbnails.firstOrNull()?.url)
                },
                onSubmit = viewModel::updatePlaylist)

            AddToPlaylistPicker(
                visible = showAddToPlaylistPicker,
                currentUserId = currentUserId,
                onDismiss = viewModel::dismissAddToPlaylistPicker,
                onPlaylistSelected = viewModel::addTracksToPlaylist)

            AddTracksToPlaylistDialog(
                visible = showAddTracksDialog,
                playlistId = playlistId,
                onDismiss = {
                    showAddTracksDialog = false
                    viewModel.refresh()
                })

            PlaylistExportDialog(
                visible = showExportDialog,
                playlistTitle = playlist?.title ?: stringResource(Res.string.playlist_loading_title),
                formats = listOf(PlaylistTransferFormat.JSPF, PlaylistTransferFormat.CSV, PlaylistTransferFormat.M3U8),
                isExporting = isExporting,
                onDismiss = viewModel::dismissExportDialog,
                onFormatSelected = viewModel::requestExport
            )
        })
}
