package org.spotube.spotube.modules.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.downloads.DownloadsScreen

private val RivoInk = Color(0xFF0B1110)
private val RivoAmber = Color(0xFFF59E0B)

@Composable
fun OfflineLibraryFallback(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AppTheme.colors.surfaceContainer)
                .border(1.5.dp, RivoInk, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "OFFLINE • DOWNLOADS",
                color = RivoAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f),
            )
            MillenniumButton(
                onClick = onRetry,
                style = MillenniumButtonStyle.Secondary,
            ) {
                Text("Retry", style = AppTheme.typography.labelSmall)
            }
        }
        DownloadsScreen(modifier = Modifier.weight(1f), compact = true)
    }
}
