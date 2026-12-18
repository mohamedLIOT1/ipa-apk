package org.spotube.spotube.modules.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.composeunstyled.Text
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumTextField
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.MediaItem
import org.spotube.spotube.core.ui.theming.AppTheme
import kotlin.time.Duration

private val RivoInk = Color(0xFF0B1110)
private val RivoTeal = Color(0xFF17A398)

@Composable
fun AddTrackDialog(
    onDismiss: () -> Unit,
    audioPlayer: AudioPlayerInterface = koinInject(),
) {
    val titleState = rememberTextFieldState()
    val artistState = rememberTextFieldState()
    val urlState = rememberTextFieldState()
    val lyricsState = rememberTextFieldState()
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.colors.surfaceContainer)
                .border(2.dp, RivoInk, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "+ ADD CUSTOM TRACK",
                    color = RivoTeal,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "✕",
                    color = AppTheme.colors.onSurfaceVariant,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onDismiss),
                )
            }

            MillenniumTextField(
                state = titleState,
                placeholder = "Track Title",
                modifier = Modifier.fillMaxWidth(),
            )
            MillenniumTextField(
                state = artistState,
                placeholder = "Artist Name",
                modifier = Modifier.fillMaxWidth(),
            )
            MillenniumTextField(
                state = urlState,
                placeholder = "Audio Stream URL (https://...)",
                modifier = Modifier.fillMaxWidth(),
            )
            MillenniumTextField(
                state = lyricsState,
                placeholder = "Lyrics (optional, LRC or plain text)",
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MillenniumButton(
                    onClick = onDismiss,
                    style = MillenniumButtonStyle.Quiet,
                    modifier = Modifier.weight(1f),
                ) { Text("Cancel") }

                MillenniumButton(
                    onClick = {
                        val title = titleState.text.toString().trim()
                        val artist = artistState.text.toString().trim().ifBlank { "Unknown Artist" }
                        val url = urlState.text.toString().trim()
                        if (title.isNotBlank() && url.isNotBlank()) {
                            scope.launch {
                                audioPlayer.load(
                                    playlist = listOf(
                                        MediaItem(
                                            title = title,
                                            artist = artist,
                                            album = "Custom Track",
                                            duration = Duration.ZERO,
                                            coverURL = "",
                                            url = url,
                                        )
                                    ),
                                    autoPlay = true,
                                    startPosition = 0,
                                )
                            }
                            onDismiss()
                        }
                    },
                    enabled = titleState.text.isNotBlank() && urlState.text.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Play Track") }
            }
        }
    }
}
