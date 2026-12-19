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
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.modules.settings.Theme

private val RivoTeal = Color(0xFF17A398)
private val RivoAmber = Color(0xFFF59E0B)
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
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF0C2A25) else Color(0xFFE6F4F2))
            .border(1.5.dp, if (isDark) Color(0xFF1D463E) else Color(0xFF9ACFC8), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
                        .clip(CircleShape)
                        .background(RivoTeal)
                )
                Text(
                    text = "RIVO EXTRA",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = RivoTeal,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, RivoInk, RoundedCornerShape(8.dp))
                        .clickable { navigationCommands.navigateTo(Routes.Search) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text("Search", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = RivoInk)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RivoAmber)
                        .border(1.dp, RivoInk, RoundedCornerShape(8.dp))
                        .clickable { showAddTrack = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text("+ Track", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = RivoInk)
                }
            }
        }

        Text(
            text = buildAnnotatedString {
                append("Welcome back, ")
                withStyle(SpanStyle(color = RivoTeal)) {
                    append(firstName)
                }
            },
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = if (isDark) Color.White else RivoInk,
        )
    }

    if (showAddTrack) {
        AddTrackDialog(onDismiss = { showAddTrack = false })
    }
}
