/* Copyright (C) 2026 Rivo Extra Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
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
import compose.icons.feathericons.RefreshCw
import compose.icons.feathericons.WifiOff
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.component.cards.MediaArtwork
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.downloads.DownloadItem
import org.spotube.spotube.modules.downloads.DownloadManager
import org.spotube.spotube.modules.downloads.DownloadStatus
import org.spotube.spotube.modules.downloads.OfflinePlaylistPickerDialog
import org.spotube.spotube.modules.library.local.LocalPlaylistRepository
import org.spotube.spotube.modules.library.local.decodeLocalCoverBase64

private val OffCard = Color(0xFF111917)
private val OffBorder = Color(0xFF21312D)
private val OffTeal = Color(0xFF1ED7B5)
private val OffAmber = Color(0xFFF59E0B)
private val OffInk = Color(0xFF0B1110)
private val OffMuted = Color(0xFF8AA09B)

internal data class OfflineAlbumGroup(
    val key: String,
    val title: String,
    val artist: String,
    val coverModel: Any?,
    val tracks: List<DownloadItem>,
)

internal fun groupDownloadsByAlbum(items: List<DownloadItem>): List<OfflineAlbumGroup> {
    val withAlbum = items.filter { !it.album.isNullOrBlank() }
    val grouped = withAlbum
        .groupBy { it.album!!.trim().lowercase() }
        .map { (key, list) ->
            val first = list.first()
            val cover = list.firstNotNullOfOrNull { it.coverBytes?.takeIf { b -> b.isNotEmpty() } ?: it.localCoverPath ?: it.artworkUrl }
            OfflineAlbumGroup(
                key = key,
                title = first.album!!.trim(),
                artist = first.artists.ifBlank { "Offline Album" },
                coverModel = cover,
                tracks = list,
            )
        }
        .sortedByDescending { it.tracks.size }
    return grouped
}

private fun DownloadItem.toLocalQueueEntry() = QueueEntry.LocalTrack(
    name = title,
    artists = artists.split(',').map(String::trim).filter(String::isNotBlank),
    duration = durationMs,
    album = album,
    coverBytes = coverBytes?.takeIf { it.isNotEmpty() },
    url = requireNotNull(savedPath),
)

@Composable
internal fun OfflineHomeSection(
    onRetry: () -> Unit,
    navigationCommands: NavigationCommands,
    downloadManager: DownloadManager = koinInject(),
    localPlaylistRepository: LocalPlaylistRepository = koinInject(),
    audioPlayerQueue: AudioPlayerQueue = koinInject(),
) {
    val scope = rememberCoroutineScope()
    val allDownloads by downloadManager.downloadsFlow.collectAsStateWithLifecycle()
    val playlists by localPlaylistRepository.playlistsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val offlineTracks = remember(allDownloads) {
        allDownloads.filter { it.status == DownloadStatus.Completed && !it.savedPath.isNullOrBlank() }
    }
    val albumGroups = remember(offlineTracks) { groupDownloadsByAlbum(offlineTracks) }
    var pickerTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) } // (title, path)
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(downloadManager) {
        downloadManager.refreshSavedDownloads()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Clean Offline Status Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(OffCard)
                .border(1.dp, OffAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(OffAmber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(FeatherIcons.WifiOff, contentDescription = null, tint = OffAmber, modifier = Modifier.size(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("OFFLINE MODE", color = OffAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                Text(
                    text = if (offlineTracks.isNotEmpty()) "${offlineTracks.size} downloaded songs ready" else "No internet connection",
                    color = OffMuted,
                    fontSize = 11.sp,
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(OffTeal)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AppIcon(FeatherIcons.RefreshCw, contentDescription = "Retry", tint = OffInk, modifier = Modifier.size(12.dp))
                Text("Retry", color = OffInk, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }

        // Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (offlineTracks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OffTeal)
                        .clickable {
                            scope.launch {
                                audioPlayerQueue.load(
                                    entries = offlineTracks.map { it.toLocalQueueEntry() },
                                    autoPlay = true,
                                    startPosition = 0,
                                )
                            }
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(FeatherIcons.Play, contentDescription = null, tint = OffInk, modifier = Modifier.size(14.dp))
                    Text("  Play All Offline", color = OffInk, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OffCard)
                    .border(1.dp, OffBorder, RoundedCornerShape(10.dp))
                    .clickable {
                        pickerTarget = null to null
                        showPicker = true
                    }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(FeatherIcons.Plus, contentDescription = null, tint = OffTeal, modifier = Modifier.size(14.dp))
                Text("  New Playlist", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Offline Albums (auto-grouped from downloaded songs!)
        if (albumGroups.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "YOUR ALBUMS (${albumGroups.size})",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    items(albumGroups, key = { it.key }) { album ->
                        Column(
                            modifier = Modifier
                                .width(132.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(OffCard)
                                .border(1.dp, OffBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch {
                                        audioPlayerQueue.load(
                                            entries = album.tracks.map { it.toLocalQueueEntry() },
                                            autoPlay = true,
                                            startPosition = 0,
                                        )
                                    }
                                }
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MediaArtwork(
                                model = album.coverModel,
                                title = album.title,
                                modifier = Modifier.fillMaxWidth().size(116.dp),
                            )
                            Text(
                                text = album.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${album.tracks.size} songs",
                                color = OffMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Local Offline Playlists
        if (playlists.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "YOUR PLAYLISTS (${playlists.size})",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val cover = remember(pl.coverBase64) { decodeLocalCoverBase64(pl.coverBase64) }
                        Column(
                            modifier = Modifier
                                .width(132.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(OffCard)
                                .border(1.dp, OffBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    navigationCommands.navigateTo(Routes.LocalPlaylist(pl.id))
                                }
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MediaArtwork(
                                model = cover,
                                title = pl.name,
                                modifier = Modifier.fillMaxWidth().size(116.dp),
                                placeholderIcon = FeatherIcons.Disc,
                            )
                            Text(
                                text = pl.name,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${pl.trackPaths.size} songs",
                                color = OffMuted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }

        // Downloaded Songs List
        if (offlineTracks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "DOWNLOADED SONGS (${offlineTracks.size})",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                )
                offlineTracks.forEachIndexed { index, item ->
                    val artModel = item.coverBytes?.takeIf { it.isNotEmpty() } ?: item.localCoverPath ?: item.artworkUrl
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(OffCard)
                            .border(1.dp, OffBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch {
                                    audioPlayerQueue.load(
                                        entries = offlineTracks.map { it.toLocalQueueEntry() },
                                        autoPlay = true,
                                        startPosition = index,
                                    )
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MediaArtwork(model = artModel, title = item.title, modifier = Modifier.size(44.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = listOfNotNull(
                                item.artists.takeIf { it.isNotBlank() },
                                item.album?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    color = OffMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(OffTeal.copy(alpha = 0.14f))
                                .clickable {
                                    pickerTarget = item.title to item.savedPath
                                    showPicker = true
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(FeatherIcons.Plus, contentDescription = "Add to playlist", tint = OffTeal, modifier = Modifier.size(14.dp))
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
                if (!path.isNullOrBlank()) {
                    scope.launch { localPlaylistRepository.addTracks(playlistId, listOf(path)) }
                }
            },
            onCreatePlaylist = { name ->
                scope.launch {
                    localPlaylistRepository.create(
                        name = name,
                        trackPaths = if (!path.isNullOrBlank()) listOf(path) else emptyList(),
                    )
                }
            },
            onDismiss = { showPicker = false },
        )
    }
}
