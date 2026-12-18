package org.spotube.spotube.modules.welcome.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import org.spotube.spotube.core.ui.component.RivoLogo
import org.spotube.spotube.core.ui.component.RivoPasswordField
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.rivo_connect.RivoConnectViewModel

private val RivoTeal = Color(0xFF17A398)
private val RivoInk = Color(0xFF0B1110)

@Composable
fun RivoAuthPage(
    contentPadding: Dp = 16.dp,
    onSignedIn: () -> Unit = {},
    viewModel: RivoConnectViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val identifierState = rememberTextFieldState()
    val passwordState = rememberTextFieldState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.colors.surfaceContainer)
                .border(2.dp, RivoInk, RoundedCornerShape(16.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RivoLogo(size = 42.dp, showText = true)
            Text(
                text = "Welcome to Rivo Extra",
                style = AppTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = AppTheme.colors.onSurface,
            )

            if (state.isLoggedIn) {
                Text(
                    text = "Signed in as ${state.userName.ifBlank { "Rivo User" }}",
                    style = AppTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = RivoTeal,
                )
                Text(
                    text = "Your Rivo account is connected for Chats, Friends Activity, and Discord Rich Presence. Tap Next to link your music plugins.",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.onSurfaceVariant,
                )
                MillenniumButton(
                    onClick = onSignedIn,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Continue to Plugins")
                }
            } else {
                Text(
                    text = "Sign in with your Rivo email & password first, then connect your music plugins in the next step.",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.onSurfaceVariant,
                )
                MillenniumTextField(
                    state = identifierState,
                    placeholder = "Email or username",
                    modifier = Modifier.fillMaxWidth(),
                )
                RivoPasswordField(
                    state = passwordState,
                    placeholder = "Password",
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage!!,
                        color = AppTheme.colors.error,
                        style = AppTheme.typography.bodySmall,
                    )
                }
                MillenniumButton(
                    onClick = {
                        viewModel.login(
                            identifierState.text.toString(),
                            passwordState.text.toString(),
                        )
                    },
                    enabled = !state.isLoading &&
                        identifierState.text.isNotBlank() &&
                        passwordState.text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.isLoading) "Signing in..." else "Sign in with Rivo")
                }
                MillenniumButton(
                    onClick = onSignedIn,
                    style = MillenniumButtonStyle.Quiet,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Skip for now")
                }
            }
        }
    }
}
