package org.spotube.spotube.modules.rivo_connect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Disc
import compose.icons.feathericons.Music
import compose.icons.feathericons.Play
import compose.icons.feathericons.Shuffle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.MediaItem
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.rivo.RivoCatalogService
import org.spotube.spotube.core.rivo.RivoPlaylistDetailDto
import org.spotube.spotube.core.rivo.RivoTrackDto
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import kotlin.time.Duration.Companion.seconds

internal suspend fun playRivoTrackList(
    audioPlayer: AudioPlayerInterface,
    tracks: List<RivoTrackDto>,
    startIndex: Int,
    albumFallback: String,
) {
    val playable = tracks.mapNotNull { t ->
        val url = t.resolvedStreamUrl
        if (url.isBlank()) null
        else MediaItem(
            title = t.title.ifBlank { "Untitled Track" },
            artist = t.artist.ifBlank { "Rivo Artist" },
            album = t.album.ifBlank { albumFallback },
            duration = t.duration.toLong().coerceAtLeast(0L).seconds,
            coverURL = t.resolvedCover,
            url = url,
        )
    }
    if (playable.isNotEmpty()) {
        audioPlayer.load(
            playlist = playable,
            autoPlay = true,
            startPosition = startIndex.coerceIn(0, playable.lastIndex),
        )
    }
}

@Composable
fun RivoAccountPlaylistScreen(
    playlistId: String,
    navigationCommands: NavigationCommands,
    catalogService: RivoCatalogService = koinInject(),
    audioPlayer: AudioPlayerInterface = koinInject(),
) {
    var detail by remember(playlistId) { mutableStateOf<RivoPlaylistDetailDto?>(null) }
    var isLoading by remember(playlistId) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val bottomInset = LocalAppShellBottomInset.current

    LaunchedEffect(playlistId) {
        isLoading = true
        detail = catalogService.fetchPlaylistDetails(playlistId)
        isLoading = false
    }

    val tracks = detail?.tracks.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RivoScreenBg)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoHeaderBg)
                .padding(
                    top = statusInsets.calculateTopPadding() + 10.dp,
                    bottom = 10.dp,
                    start = 10.dp,
                    end = 16.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { navigationCommands.pop() },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.ArrowLeft,
                    contentDescription = "Back",
                    tint = RivoTealBright,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = detail?.name?.ifBlank { "Playlist" } ?: "PLAYLIST",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val vis = if (detail?.isPublic == false) "PRIVATE" else "PUBLIC"
                Text(
                    text = "PLAYLIST • ${tracks.size} TRACKS • $vis",
                    color = RivoTeal,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF182623)))

        if (isLoading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Loading playlist...", color = RivoMuted, fontSize = 13.sp)
            }
            return@Column
        }

        if (detail == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Could not load this playlist.", color = RivoMuted, fontSize = 13.sp)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RivoCardBg)
                        .border(1.dp, RivoBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF172724)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val cover = detail?.resolvedCover.orEmpty()
                            if (cover.isNotBlank()) {
                                AsyncImage(
                                    model = cover,
                                    contentDescription = detail?.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)),
                                )
                            } else {
                                AppIcon(
                                    imageVector = FeatherIcons.Disc,
                                    contentDescription = null,
                                    tint = RivoTeal,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = detail?.name.orEmpty(),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${tracks.size} Tracks • ${detail?.ownerName?.ifBlank { "Rivo" } ?: "Rivo"}",
                                color = RivoMuted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RivoTealBright)
                                .clickable(enabled = tracks.isNotEmpty()) {
                                    scope.launch {
                                        playRivoTrackList(audioPlayer, tracks, 0, detail?.name.orEmpty())
                                    }
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(FeatherIcons.Play, contentDescription = null, tint = RivoInk, modifier = Modifier.size(14.dp))
                            Text("  PLAY ALL", color = RivoInk, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF162220))
                                .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                                .clickable(enabled = tracks.isNotEmpty()) {
                                    scope.launch {
                                        playRivoTrackList(audioPlayer, tracks.shuffled(), 0, detail?.name.orEmpty())
                                    }
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(FeatherIcons.Shuffle, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("  SHUFFLE", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No tracks in this playlist yet.", color = RivoMuted, fontSize = 13.sp)
                    }
                }
            } else {
                itemsIndexed(tracks, key = { idx, t -> "${t.resolvedId}-$idx" }) { idx, track ->
                    RivoTrackListRow(
                        track = track,
                        onPlay = {
                            scope.launch {
                                playRivoTrackList(audioPlayer, tracks, idx, detail?.name.orEmpty())
                            }
                        },
                    )
                }
            }

            item { Spacer(Modifier.height(bottomInset + 20.dp)) }
        }
    }
}

@Composable
internal fun RivoTrackListRow(
    track: RivoTrackDto,
    onPlay: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RivoCardBg)
            .border(1.dp, Color(0xFF1A2825), RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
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
            if (track.resolvedCover.isNotBlank()) {
                AsyncImage(
                    model = track.resolvedCover,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)),
                )
            } else {
                AppIcon(FeatherIcons.Music, contentDescription = null, tint = RivoTeal, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title.ifBlank { "Untitled" },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist.ifBlank { "Unknown Artist" },
                color = RivoMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(RivoTealBright),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(FeatherIcons.Play, contentDescription = "Play", tint = RivoInk, modifier = Modifier.size(13.dp))
        }
    }
}
