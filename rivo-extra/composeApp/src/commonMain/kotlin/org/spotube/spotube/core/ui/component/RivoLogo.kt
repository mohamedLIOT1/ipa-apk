package org.spotube.spotube.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.spotube.spotube.core.ui.theming.AppTheme

private val RivoTeal = Color(0xFF17A398)
private val RivoTealLight = Color(0xFF26C4B7)
private val RivoInk = Color(0xFF0B1110)

@Composable
fun RivoLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    showText: Boolean = false,
) {
    val offsetDp = (size.value * 0.08f).coerceAtLeast(2f).dp
    val letterSize = (size.value * 0.56f).sp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.size(size + offsetDp)) {
            // Teal Offset Disc (3D depth backing)
            Box(
                modifier = Modifier
                    .size(size)
                    .offset(x = offsetDp, y = offsetDp)
                    .clip(CircleShape)
                    .background(RivoTeal)
                    .border(2.dp, RivoInk, CircleShape)
            )
            // Front White Disc with bold R
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.5.dp, RivoInk, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "R",
                    color = RivoInk,
                    fontSize = letterSize,
                    fontWeight = FontWeight.Black,
                )
            }
        }

        if (showText) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "RIVO",
                        color = AppTheme.colors.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(RivoTeal)
                            .border(1.5.dp, RivoInk, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "EXTRA",
                            color = RivoInk,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Text(
                    text = "Sound Relief",
                    color = RivoTealLight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
