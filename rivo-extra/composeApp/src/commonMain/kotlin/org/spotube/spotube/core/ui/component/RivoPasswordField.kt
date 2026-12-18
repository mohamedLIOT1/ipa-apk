package org.spotube.spotube.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.spotube.spotube.core.ui.theming.AppTheme

private val RivoInk = Color(0xFF0B1110)
private val RivoTeal = Color(0xFF17A398)

@Composable
fun RivoPasswordField(
    state: TextFieldState,
    placeholder: String = "Password",
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppTheme.colors.surface)
            .border(2.dp, RivoInk, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (state.text.isEmpty()) {
                Text(
                    text = placeholder,
                    color = AppTheme.colors.onSurfaceVariant,
                    style = AppTheme.typography.bodyMedium,
                )
            }
            BasicSecureTextField(
                state = state,
                textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                textStyle = AppTheme.typography.bodyMedium.copy(color = AppTheme.colors.onSurface),
                cursorBrush = SolidColor(RivoTeal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = if (visible) "HIDE" else "SHOW",
            color = RivoTeal,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.clickable { visible = !visible },
        )
    }
}
