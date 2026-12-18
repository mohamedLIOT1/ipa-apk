package org.spotube.spotube.modules.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import org.koin.compose.koinInject
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.modules.settings.Theme

private val RivoTeal = Color(0xFF17A398)
private val RivoAmber = Color(0xFFF59E0B)
private val RivoCrimson = Color(0xFFDC2626)
private val RivoInk = Color(0xFF0B1110)

@Composable
fun RivoHomeHeroBanner(
    navigationCommands: NavigationCommands,
    modifier: Modifier = Modifier,
    settingsRepository: SettingsRepository = koinInject(),
) {
    val settings by settingsRepository.userSettings.collectAsStateWithLifecycle(initialValue = null)
    val isDark = settings?.theme != Theme.LIGHT
    val firstName = settings?.rivoUserName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "Listener"
    var showAddTrack by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDark) Color(0xFF0C2A25) else Color(0xFFE6F4F2))
            .border(2.dp, if (isDark) RivoInk else Color(0xFF9ACFC8), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // White Top Pill Badge matching Rivo frame_001
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White)
                .border(1.5.dp, RivoInk, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(RivoTeal)
            )
            Text(
                text = "RIVO EXTRA FLOW",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = RivoInk,
            )
        }

        // Greeting Heading
        Text(
            text = buildAnnotatedString {
                append("Good afternoon, ")
                withStyle(SpanStyle(color = RivoTeal)) {
                    append(firstName)
                }
            },
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
            color = if (isDark) Color.White else RivoInk,
        )

        Text(
            text = "Stream Egyptian rap, indie hits, retro cassettes, and personalized mixes. Crystal-clear audio, zero ads.",
            style = AppTheme.typography.bodySmall,
            color = if (isDark) Color(0xFFA7C4BE) else Color(0xFF335C55),
        )

        // White CTA + Amber "+ Add Track" Button matching frame_001
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(2.dp, RivoInk, RoundedCornerShape(10.dp))
                    .clickable { navigationCommands.navigateTo(Routes.Search) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "▶  SEARCH MUSIC",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = RivoInk,
                )
            }

            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RivoAmber)
                    .border(2.dp, RivoInk, RoundedCornerShape(10.dp))
                    .clickable { showAddTrack = true }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+ Add Track",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = RivoInk,
                )
            }
        }

        // White RIVO SOUND LAB / RIVO CASSETTE Card matching frame_001
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFDFBF7))
                .border(2.dp, RivoInk, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "RIVO SOUND LAB",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = RivoInk,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(RivoCrimson)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "HI-FI",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RivoTeal)
                        .border(2.dp, RivoInk, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(2.dp, RivoInk, CircleShape)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "RIVO CASSETTE",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = RivoInk,
                    )
                    Text(
                        text = "CHATS • DISCORD • QURAN",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = RivoTeal,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(RivoInk)
                            .clickable { navigationCommands.navigateTo(Routes.RivoConnect) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "▶  CHATS & DISCORD",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }

    if (showAddTrack) {
        AddTrackDialog(onDismiss = { showAddTrack = false })
    }
}
