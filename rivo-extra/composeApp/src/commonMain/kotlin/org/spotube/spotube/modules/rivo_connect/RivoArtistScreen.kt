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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.CheckCircle
import compose.icons.feathericons.Play
import compose.icons.feathericons.Shuffle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoArtistDetailDto
import org.spotube.spotube.core.rivo.RivoCatalogService
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.search.SearchRepository
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

@Composable
fun RivoArtistScreen(
    artistName: String,
    navigationCommands: NavigationCommands,
    catalogService: RivoCatalogService = koinInject(),
    audioPlayer: AudioPlayerInterface = koinInject(),
    pluginManager: PluginManager = koinInject(),
    searchRepository: SearchRepository = koinInject(),
) {
    var artist by remember(artistName) { mutableStateOf<RivoArtistDetailDto?>(null) }
    var isLoading by remember(artistName) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val bottomInset = LocalAppShellBottomInset.current

    LaunchedEffect(artistName) {
        isLoading = true
        // Unify with the active metadata plugin's Artist page so there aren't 2 separate profiles
        if (pluginManager.selectedMetadataPlugin.value != null) {
            val matched = runCatching {
                val results = searchRepository.searchArtists(artistName)?.items.orEmpty()
                results.firstOrNull { it.data.name.equals(artistName.trim(), ignoreCase = true) }
                    ?: results.firstOrNull()
            }.getOrNull()
            if (matched != null && matched.data.id.isNotBlank()) {
                navigationCommands.pop()
                navigationCommands.navigateTo(Routes.Artist(matched.data.id))
                return@LaunchedEffect
            }
        }
        artist = catalogService.fetchArtistProfile(artistName)
        isLoading = false
    }

    val tracks = artist?.tracks?.ifEmpty { artist?.topTracks }.orEmpty()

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
                    text = artist?.name?.ifBlank { artistName } ?: artistName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "ARTIST • ${tracks.size} TRACKS",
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
                Text("Loading artist...", color = RivoMuted, fontSize = 13.sp)
            }
            return@Column
        }

        if (artist == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Could not load artist \"$artistName\".", color = RivoMuted, fontSize = 13.sp)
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        RivoAvatar(
                            name = artist?.name ?: artistName,
                            avatarUrl = artist?.resolvedAvatar.orEmpty(),
                            size = 72.dp,
                            cornerRadius = 14.dp,
                            borderColor = RivoTeal,
                            borderWidth = 1.6.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = artist?.name.orEmpty(),
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (artist?.isVerified == true) {
                                    AppIcon(
                                        imageVector = FeatherIcons.CheckCircle,
                                        contentDescription = "Verified",
                                        tint = RivoTealBright,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${tracks.size} Songs • ${artist?.albums?.size ?: 0} Albums",
                                color = RivoTeal,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (!artist?.bio.isNullOrBlank()) {
                                Text(
                                    text = artist!!.bio,
                                    color = RivoMuted,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                                        playRivoTrackList(audioPlayer, tracks, 0, artist?.name.orEmpty())
                                    }
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(FeatherIcons.Play, contentDescription = null, tint = RivoInk, modifier = Modifier.size(14.dp))
                            Text("  PLAY TOP", color = RivoInk, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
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
                                        playRivoTrackList(audioPlayer, tracks.shuffled(), 0, artist?.name.orEmpty())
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

            item {
                Text(
                    text = "SONGS (${tracks.size})",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            itemsIndexed(tracks, key = { idx, t -> "${t.resolvedId}-$idx" }) { idx, track ->
                RivoTrackListRow(
                    track = track,
                    onPlay = {
                        scope.launch {
                            playRivoTrackList(audioPlayer, tracks, idx, artist?.name.orEmpty())
                        }
                    },
                )
            }

            item { Spacer(Modifier.height(bottomInset + 20.dp)) }
        }
    }
}
