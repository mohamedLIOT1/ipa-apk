/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Disc
import compose.icons.feathericons.Play
import compose.icons.feathericons.Plus
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.millennium.composables.MillenniumStripedProgress
import org.spotube.millennium.theme.MillenniumTheme
import org.spotube.millennium.theme.millenniumSurface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.component.ApplicationMainBar
import org.spotube.spotube.core.ui.component.cards.MediaArtwork
import org.spotube.spotube.core.ui.component.cards.MediaEmptyState
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appPanelBrush
import org.spotube.spotube.modules.library.local.LocalPlaylistRepository
import org.spotube.spotube.modules.library.local.decodeLocalCoverBase64
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxCloseSquare
import org.spotube.spotube.resources.iconsax.IconsaxDirectboxReceive
import org.spotube.spotube.resources.iconsax.IconsaxRefreshRight
import org.spotube.spotube.resources.iconsax.IconsaxTrash
import spotube.composeapp.generated.resources.*

private val DownloadTeal = Color(0xFF1ED7B5)
private val DownloadInk = Color(0xFF0B1110)
private val DownloadCard = Color(0xFF111917)
private val DownloadBorder = Color(0xFF21312D)
private val DownloadMuted = Color(0xFF8AA09B)

private enum class DownloadsFilter { All, Albums, Playlists }

@Composable
fun DownloadsScreen(
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = koinViewModel(),
    headerInAppBar: Boolean = false,
    compact: Boolean = false,
    topContent: @Composable () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val localPlaylistRepository: LocalPlaylistRepository = koinInject()
    val audioPlayerQueue: AudioPlayerQueue = koinInject()
    val navigationCommands: NavigationCommands = koinInject()
    val playlists by localPlaylistRepository.playlistsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var filter by remember { mutableStateOf(DownloadsFilter.All) }
    var pickerTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    val completedRows = remember(state.items) {
        state.items.filter { it.status == DownloadStatus.Completed && !it.localPath.isNullOrBlank() }
    }
    val albumGroups = remember(completedRows) {
        completedRows
            .filter { !it.album.isNullOrBlank() }
            .groupBy { it.album!!.trim().lowercase() }
            .map { (key, list) ->
                Triple(key, list.first().album!!.trim(), list)
            }
            .sortedByDescending { it.third.size }
    }

    LaunchedEffect(viewModel) {
        viewModel.refresh()
    }
    Column(modifier.fillMaxSize()) {
        if (headerInAppBar) {
            ApplicationMainBar(
                backButton = false,
                title = { DownloadsToolbarTitle() },
                subtitle = { DownloadsToolbarSummary(state) },
                actions = { DownloadsToolbarActions(state, viewModel::refresh) }
            )
            topContent()
        }

        // Clean organization chips: All | Albums | Playlists + New Playlist
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp, start = if (headerInAppBar) 12.dp else 0.dp, end = if (headerInAppBar) 12.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip("All (${state.items.size})", filter == DownloadsFilter.All) { filter = DownloadsFilter.All }
            FilterChip("Albums (${albumGroups.size})", filter == DownloadsFilter.Albums) { filter = DownloadsFilter.Albums }
            FilterChip("Playlists (${playlists.size})", filter == DownloadsFilter.Playlists) { filter = DownloadsFilter.Playlists }
            Box(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DownloadTeal.copy(alpha = 0.16f))
                    .border(1.dp, DownloadTeal.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .clickable {
                        pickerTarget = null to null
                        showPicker = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(FeatherIcons.Plus, contentDescription = "New offline playlist", tint = DownloadTeal, modifier = Modifier.size(14.dp))
            }
        }

        when (filter) {
            DownloadsFilter.All -> {
                DownloadsContent(
                    state = state,
                    onPlay = viewModel::play,
                    onAddToPlaylist = { row ->
                        pickerTarget = row.title to row.localPath
                        showPicker = true
                    },
                    onCancel = viewModel::cancel,
                    onRetry = viewModel::retry,
                    onRemove = viewModel::remove,
                    onFetchLyrics = viewModel::fetchLyrics,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.weight(1f)
                        .then(if (headerInAppBar) Modifier.padding(horizontal = 12.dp) else Modifier),
                    showHeader = !headerInAppBar && !compact
                )
            }

            DownloadsFilter.Albums -> {
                val inset = LocalAppShellBottomInset.current
                if (albumGroups.isEmpty()) {
                    MediaEmptyState(
                        Iconsax.IconsaxDirectboxReceive,
                        "No albums yet",
                        Modifier.weight(1f).padding(bottom = inset),
                        description = "Songs from the same album are automatically grouped here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .then(if (headerInAppBar) Modifier.padding(horizontal = 12.dp) else Modifier),
                        contentPadding = PaddingValues(top = 4.dp, bottom = inset + 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(albumGroups, key = { it.first }) { (_, albumName, rows) ->
                            val artModel = rows.firstNotNullOfOrNull { it.coverBytes ?: it.localCoverPath ?: it.artworkUrl }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DownloadCard)
                                    .border(1.dp, DownloadBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        scope.launch {
                                            audioPlayerQueue.load(
                                                entries = rows.map { it.toLocalQueueEntry() },
                                                autoPlay = true,
                                                startPosition = 0,
                                            )
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MediaArtwork(artModel, albumName, Modifier.size(50.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(albumName, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${rows.size} songs • ${rows.first().artists.ifBlank { "Album" }}", color = DownloadMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Box(
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(DownloadTeal),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIcon(FeatherIcons.Play, contentDescription = "Play album", tint = DownloadInk, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            DownloadsFilter.Playlists -> {
                val inset = LocalAppShellBottomInset.current
                if (playlists.isEmpty()) {
                    MediaEmptyState(
                        Iconsax.IconsaxDirectboxReceive,
                        "No offline playlists yet",
                        Modifier.weight(1f).padding(bottom = inset),
                        description = "Create a playlist to organize your downloaded music.",
                        action = {
                            MillenniumButton(
                                onClick = {
                                    pickerTarget = null to null
                                    showPicker = true
                                },
                                style = MillenniumButtonStyle.Primary
                            ) {
                                Text("Create Playlist", style = AppTheme.typography.labelMedium)
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .then(if (headerInAppBar) Modifier.padding(horizontal = 12.dp) else Modifier),
                        contentPadding = PaddingValues(top = 4.dp, bottom = inset + 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            val cover = remember(pl.coverBase64) { decodeLocalCoverBase64(pl.coverBase64) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DownloadCard)
                                    .border(1.dp, DownloadBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        navigationCommands.navigateTo(Routes.LocalPlaylist(pl.id))
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MediaArtwork(cover, pl.name, Modifier.size(50.dp), placeholderIcon = FeatherIcons.Disc)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(pl.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pl.trackPaths.size} songs", color = DownloadMuted, fontSize = 11.sp)
                                }
                                MillenniumIconButton(
                                    onClick = { viewModel.deleteLocalPlaylist(pl.id) },
                                    modifier = Modifier.size(34.dp),
                                    style = MillenniumIconButtonStyle.Secondary,
                                ) {
                                    AppIcon(Iconsax.IconsaxTrash, contentDescription = "Delete playlist", modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        val (title, path) = pickerTarget ?: (null to null)
        OfflinePlaylistPickerDialog(
            trackTitle = title,
            playlists = playlists,
            onAddToPlaylist = { playlistId ->
                if (!path.isNullOrBlank()) viewModel.addTrackToPlaylist(playlistId, path)
            },
            onCreatePlaylist = { name ->
                viewModel.createPlaylistWithTrack(name, path)
            },
            onDismiss = { showPicker = false },
        )
    }
}

private fun DownloadRowUiState.toLocalQueueEntry() = QueueEntry.LocalTrack(
    name = title,
    artists = artists.split(',').map(String::trim).filter(String::isNotBlank),
    duration = durationMs,
    album = album,
    coverBytes = coverBytes?.takeIf { it.isNotEmpty() },
    url = requireNotNull(localPath),
)

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) DownloadTeal else DownloadCard)
            .border(1.dp, if (selected) DownloadTeal else DownloadBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) DownloadInk else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun DownloadsToolbarTitle() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppIcon(
            Iconsax.IconsaxDirectboxReceive,
            null,
            tint = AppTheme.colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            stringResource(Res.string.library_tab_downloads),
            style = AppTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun DownloadsToolbarSummary(state: DownloadsUiState) {
    val folderLabel = state.folder
        .trimEnd('/', '\\')
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifBlank { "Offline" }
    val summary = if (state.items.isNotEmpty()) {
        buildString {
            if (state.activeCount > 0) append("${state.activeCount} downloading • ")
            append("${state.completedCount} offline")
        }
    } else {
        "Saved to $folderLabel"
    }
    Text(
        text = summary,
        style = AppTheme.typography.labelSmall,
        color = AppTheme.colors.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 26.dp)
    )
}

@Composable
internal fun DownloadsToolbarActions(state: DownloadsUiState, onRefresh: () -> Unit) {
    MillenniumIconButton(
        onClick = onRefresh,
        modifier = Modifier.size(34.dp),
        style = MillenniumIconButtonStyle.Secondary
    ) {
        AppIcon(
            Iconsax.IconsaxRefreshRight,
            contentDescription = stringResource(Res.string.library_action_refresh_local_tracks),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun DownloadsContent(
    state: DownloadsUiState,
    onPlay: (String) -> Unit,
    onAddToPlaylist: (DownloadRowUiState) -> Unit = {},
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRemove: (String) -> Unit,
    onFetchLyrics: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val inset = LocalAppShellBottomInset.current
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
            if (showHeader) Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    DownloadsToolbarTitle()
                    DownloadsToolbarSummary(state)
                }
                DownloadsToolbarActions(state, onRefresh)
            }
            if (state.items.isEmpty()) MediaEmptyState(
                Iconsax.IconsaxDirectboxReceive,
                stringResource(Res.string.downloads_empty),
                Modifier.fillMaxWidth().padding(top = 24.dp, bottom = inset),
                description = "Downloaded songs appear here for offline playback.",
                action = {
                    MillenniumButton(
                        onClick = onRefresh,
                        style = MillenniumButtonStyle.Secondary
                    ) {
                        Text("Refresh", style = AppTheme.typography.labelMedium)
                    }
                }
            )
            else LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = 2.dp,
                    bottom = inset + 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.items, key = { it.id }) { row ->
                    DownloadListRow(
                        item = row,
                        onPlay = { onPlay(row.id) },
                        onAddToPlaylist = { onAddToPlaylist(row) },
                        onCancel = { onCancel(row.id) },
                        onRetry = { onRetry(row.id) },
                        onRemove = { onRemove(row.id) },
                        onFetchLyrics = { onFetchLyrics(row.id) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun DownloadListRow(
    item: DownloadRowUiState,
    onPlay: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onFetchLyrics: () -> Unit = {}
) {
    val colors = MillenniumTheme.colors
    val canPlayOffline = item.status == DownloadStatus.Completed && !item.localPath.isNullOrBlank()
    val artModel = item.coverBytes?.takeIf { it.isNotEmpty() } ?: item.localCoverPath ?: item.artworkUrl
    Row(
        Modifier
            .fillMaxWidth()
            .millenniumSurface(
                background = appPanelBrush(),
                shape = RoundedCornerShape(10.dp),
                borderColor = colors.border,
                borderWidth = 1.dp,
                innerGlowColor = colors.highlight.copy(alpha = 0.16f)
            )
            .let { if (canPlayOffline) it.clickable(onClick = onPlay) else it }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MediaArtwork(artModel, item.title, Modifier.size(46.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.title,
                style = AppTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = listOfNotNull(
                item.artists.takeIf { it.isNotBlank() },
                item.album?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                when (item.status) {
                    DownloadStatus.Downloading -> stringResource(
                        Res.string.downloads_status_downloading,
                        item.percent
                    )

                    DownloadStatus.Queued -> stringResource(Res.string.downloads_status_queued)
                    DownloadStatus.Completed -> if (canPlayOffline) "Ready offline" else stringResource(Res.string.downloads_status_completed)
                    DownloadStatus.Cancelled -> stringResource(Res.string.downloads_status_cancelled)
                    is DownloadStatus.Failed -> if (item.error != null) stringResource(
                        Res.string.downloads_status_failed_error,
                        item.error
                    ) else stringResource(Res.string.downloads_status_failed)
                },
                style = AppTheme.typography.labelSmall,
                fontSize = 10.5.sp,
                color = when (item.status) {
                    is DownloadStatus.Failed -> AppTheme.colors.error
                    DownloadStatus.Completed -> AppTheme.colors.primary
                    else -> AppTheme.colors.onSurfaceVariant
                },
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (item.status == DownloadStatus.Downloading) MillenniumStripedProgress(
                progress = item.progress,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                height = 5.dp
            )
        }
        if (canPlayOffline) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(DownloadTeal.copy(alpha = 0.14f))
                    .clickable(onClick = onAddToPlaylist),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(
                    FeatherIcons.Plus,
                    contentDescription = "Add to playlist",
                    tint = DownloadTeal,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DownloadTeal)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(
                    FeatherIcons.Play,
                    contentDescription = "Play offline",
                    tint = DownloadInk,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        if (item.canFetchLyrics) {
            MillenniumButton(
                onClick = onFetchLyrics,
                style = MillenniumButtonStyle.Secondary
            ) {
                Text("Lyrics", style = AppTheme.typography.labelSmall)
            }
        }
        MillenniumIconButton(
            onClick = when (item.action) {
                DownloadRowAction.Cancel -> onCancel
                DownloadRowAction.Retry -> onRetry
                DownloadRowAction.Remove -> onRemove
            },
            modifier = Modifier.size(32.dp),
            style = MillenniumIconButtonStyle.Secondary
        ) {
            AppIcon(
                when (item.action) {
                    DownloadRowAction.Cancel -> Iconsax.IconsaxCloseSquare
                    DownloadRowAction.Retry -> Iconsax.IconsaxRefreshRight
                    DownloadRowAction.Remove -> Iconsax.IconsaxTrash
                },
                stringResource(
                    when (item.action) {
                        DownloadRowAction.Cancel -> Res.string.downloads_action_cancel
                        DownloadRowAction.Retry -> Res.string.downloads_action_retry
                        DownloadRowAction.Remove -> Res.string.downloads_action_remove
                    }
                ),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
