/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.downloads

import org.spotube.spotube.core.ui.theming.appPanelBrush
import org.spotube.millennium.composables.MillenniumStripedProgress
import androidx.compose.foundation.background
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
import compose.icons.feathericons.Play
import org.spotube.spotube.core.ui.component.cards.MediaArtwork
import org.spotube.spotube.core.ui.component.cards.MediaEmptyState
import org.spotube.spotube.core.ui.component.ApplicationMainBar
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxDirectboxReceive
import org.spotube.spotube.resources.iconsax.IconsaxCloseSquare
import org.spotube.spotube.resources.iconsax.IconsaxRefreshRight
import org.spotube.spotube.resources.iconsax.IconsaxTrash
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.millennium.theme.MillenniumTheme
import org.spotube.millennium.theme.millenniumSurface
import spotube.composeapp.generated.resources.*

private val DownloadTeal = Color(0xFF1ED7B5)
private val DownloadInk = Color(0xFF0B1110)

@Composable
fun DownloadsScreen(
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = koinViewModel(),
    headerInAppBar: Boolean = false,
    compact: Boolean = false,
    topContent: @Composable () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
        DownloadsContent(
            state = state,
            onPlay = viewModel::play,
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
                Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp),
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
                    top = 4.dp,
                    bottom = inset + 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.items, key = { it.id }) { row ->
                    DownloadListRow(
                        item = row,
                        onPlay = { onPlay(row.id) },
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
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onFetchLyrics: () -> Unit = {}
) {
    val colors = MillenniumTheme.colors
    val canPlayOffline = item.status == DownloadStatus.Completed && !item.localPath.isNullOrBlank()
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
        MediaArtwork(item.artworkUrl, item.title, Modifier.size(46.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.title,
                style = AppTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.artists.isNotBlank()) {
                Text(
                    item.artists,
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DownloadTeal)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(
                    FeatherIcons.Play,
                    contentDescription = "Play offline",
                    tint = DownloadInk,
                    modifier = Modifier.size(14.dp)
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
            modifier = Modifier.size(34.dp),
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
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
