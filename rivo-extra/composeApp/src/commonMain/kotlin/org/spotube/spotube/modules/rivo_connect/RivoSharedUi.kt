package org.spotube.spotube.modules.rivo_connect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.X
import org.spotube.millennium.composables.MillenniumTextField
import org.spotube.spotube.core.rivo.resolveRivoMediaUrl
import org.spotube.spotube.core.ui.component.RivoLogo
import org.spotube.spotube.core.ui.component.RivoPasswordField
import org.spotube.spotube.core.ui.theming.AppIcon

internal val RivoScreenBg = Color(0xFF0A1110)
internal val RivoHeaderBg = Color(0xFF0D1614)
internal val RivoCardBg = Color(0xFF111917)
internal val RivoCardInnerBg = Color(0xFF0C1412)
internal val RivoBorder = Color(0xFF21312D)
internal val RivoTeal = Color(0xFF17A398)
internal val RivoTealBright = Color(0xFF1ED7B5)
internal val RivoAmber = Color(0xFFF59E0B)
internal val RivoInk = Color(0xFF0B1110)
internal val RivoMuted = Color(0xFF8AA09B)
internal val RivoDiscordBg = Color(0xFF1E1B4B)
internal val RivoDiscordBorder = Color(0xFF4F46E5)
internal val RivoDiscordSub = Color(0xFFC7D2FE)
internal val RivoOnlineGreen = Color(0xFF22C55E)
internal val RivoRed = Color(0xFFEF4444)

@Composable
internal fun RivoModalHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoHeaderBg)
                .padding(
                    top = statusInsets.calculateTopPadding() + 12.dp,
                    bottom = 12.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RivoTeal),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = RivoInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = subtitle,
                        color = RivoTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                trailingAction?.invoke()
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF162220))
                        .border(1.dp, RivoBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.X,
                        contentDescription = "Close",
                        tint = Color(0xFFB5C7C2),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF182623))
        )
    }
}

@Composable
internal fun RivoAvatar(
    name: String,
    avatarUrl: String,
    size: Dp = 40.dp,
    cornerRadius: Dp? = null,
    showOnlineDot: Boolean = false,
    isOnline: Boolean = false,
    borderColor: Color = RivoBorder,
    borderWidth: Dp = 1.2.dp,
) {
    val shape = if (cornerRadius != null) RoundedCornerShape(cornerRadius) else CircleShape
    val resolvedUrl = resolveRivoMediaUrl(avatarUrl)
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(Color(0xFF182824))
                .border(borderWidth, borderColor, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (resolvedUrl.isNotBlank()) {
                AsyncImage(
                    model = resolvedUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size).clip(shape),
                )
            } else {
                Text(
                    text = name.firstOrNull()?.uppercase() ?: "R",
                    color = RivoTeal,
                    fontSize = (size.value * 0.4f).sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) RivoOnlineGreen else Color(0xFF4B5563))
                    .border(2.dp, RivoCardBg, CircleShape)
            )
        }
    }
}

@Composable
internal fun RivoLoginCard(
    isLoading: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onRegister: ((String, String, String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var isSignUp by remember { mutableStateOf(false) }
    val nameState = rememberTextFieldState()
    val identifierState = rememberTextFieldState()
    val passwordState = rememberTextFieldState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(RivoCardBg)
            .border(1.dp, RivoBorder, RoundedCornerShape(18.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RivoLogo(size = 34.dp, showText = true)
        if (onRegister != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (!isSignUp) RivoTeal else RivoCardInnerBg)
                        .border(1.dp, if (!isSignUp) RivoTeal else RivoBorder, RoundedCornerShape(9.dp))
                        .clickable { isSignUp = false },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "SIGN IN",
                        color = if (!isSignUp) RivoInk else RivoMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSignUp) RivoTeal else RivoCardInnerBg)
                        .border(1.dp, if (isSignUp) RivoTeal else RivoBorder, RoundedCornerShape(9.dp))
                        .clickable { isSignUp = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "CREATE ACCOUNT",
                        color = if (isSignUp) RivoInk else RivoMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
        Text(
            text = if (isSignUp) {
                "Create a Rivo account synced with the live Rivo database for playlists, chat, and Discord presence."
            } else {
                "Sign in with your Rivo account to sync playlists, Discord Rich Presence, chat, and live listening stats."
            },
            fontSize = 12.sp,
            color = RivoMuted,
        )
        if (isSignUp) {
            MillenniumTextField(
                state = nameState,
                placeholder = "Display name",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        MillenniumTextField(
            state = identifierState,
            placeholder = if (isSignUp) "Email address" else "Email or username",
            modifier = Modifier.fillMaxWidth(),
        )
        RivoPasswordField(
            state = passwordState,
            placeholder = "Password",
            modifier = Modifier.fillMaxWidth(),
        )
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = Color(0xFFF87171),
                fontSize = 12.sp,
            )
        }
        val canSubmit = !isLoading &&
            identifierState.text.isNotBlank() &&
            passwordState.text.isNotBlank() &&
            (!isSignUp || nameState.text.isNotBlank())
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (canSubmit) RivoTeal else Color(0xFF1F312D))
                .clickable(enabled = canSubmit) {
                    if (isSignUp && onRegister != null) {
                        onRegister(
                            nameState.text.toString(),
                            identifierState.text.toString(),
                            passwordState.text.toString(),
                        )
                    } else {
                        onLogin(identifierState.text.toString(), passwordState.text.toString())
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    isLoading && isSignUp -> "CREATING ACCOUNT..."
                    isLoading -> "SIGNING IN..."
                    isSignUp -> "CREATE RIVO ACCOUNT"
                    else -> "SIGN IN TO RIVO"
                },
                color = if (canSubmit) RivoInk else RivoMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
            )
        }
    }
}
