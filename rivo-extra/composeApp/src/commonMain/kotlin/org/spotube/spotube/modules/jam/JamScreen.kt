package org.spotube.spotube.modules.jam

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.core.ui.theming.AppIcon
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Radio
import compose.icons.feathericons.Settings
import compose.icons.feathericons.Users
import compose.icons.feathericons.X
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumTextField
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.modules.settings.sections.JamNameSettingCard
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset

internal val JamBg = Color(0xFF0A1110)
internal val JamCard = Color(0xFF111917)
internal val JamCardBorder = Color(0xFF21312D)
internal val JamTeal = Color(0xFF17A398)
internal val JamAmber = Color(0xFFF59E0B)
internal val JamInk = Color(0xFF0B1110)
internal val JamMuted = Color(0xFF8AA09B)
internal val JamRed = Color(0xFFEF4444)

@Composable
fun JamScreen(
    navigationCommands: NavigationCommands,
    audioPlayer: AudioPlayerInterface = koinInject(),
) {
    val viewModel = koinViewModel<JamViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTrack by audioPlayer.currentMediaItemFlow.collectAsStateWithLifecycle()
    val playerState by audioPlayer.playerStateFlow.collectAsStateWithLifecycle()
    val position by audioPlayer.positionFlow.collectAsStateWithLifecycle()
    val duration by audioPlayer.durationFlow.collectAsStateWithLifecycle()
    val queue by audioPlayer.playlistFlow.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shellBottomInset = LocalAppShellBottomInset.current
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val hostLocked by viewModel.hostOnlyControl.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JamBg)
    ) {
        // Rivo Jam Modal Header (matches video Sheet 2 frames 18–19)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0D1614))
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
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(JamTeal),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.Radio,
                        contentDescription = "Jam",
                        tint = JamInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "JAM SESSION",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (state.isActive) Color(0xFF22C55E) else JamAmber)
                        )
                    }
                    Text(
                        text = "Listen together with friends in real-time",
                        color = JamMuted,
                        fontSize = 11.sp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF162220))
                    .border(1.dp, JamCardBorder, RoundedCornerShape(10.dp))
                    .clickable { navigationCommands.pop() },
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF182623))
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = shellBottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                state.error?.let { error ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(JamRed.copy(alpha = 0.14f))
                            .border(1.dp, JamRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = error,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Dismiss",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable { viewModel.clearError() },
                        )
                    }
                }

                if (state.isActive) {
                    JamActiveSessionContent(
                        state = state,
                        hostLocked = hostLocked,
                        onToggleHostLock = viewModel::toggleHostOnlyControl,
                        currentTrack = currentTrack,
                        isPlaying = playerState == PlayerState.PLAYING,
                        positionSeconds = position.inWholeSeconds,
                        durationSeconds = duration.inWholeSeconds,
                        queueCount = queue.size,
                        onCopyCode = {
                            clipboard.setText(AnnotatedString(state.roomCode.orEmpty()))
                            viewModel.onCodeCopied()
                        },
                        onInviteInChat = {
                            navigationCommands.navigateTo(Routes.RivoChat)
                        },
                        onSyncAudio = {
                            viewModel.requestSync()
                            scope.launch {
                                if (playerState != PlayerState.PLAYING) {
                                    audioPlayer.play()
                                } else {
                                    audioPlayer.seekTo(position)
                                }
                            }
                        },
                        onTogglePlay = {
                            scope.launch {
                                if (playerState == PlayerState.PLAYING) audioPlayer.pause()
                                else audioPlayer.play()
                            }
                        },
                        onSkipPrev = { scope.launch { audioPlayer.skipToPrevious() } },
                        onSkipNext = { scope.launch { audioPlayer.skipToNext() } },
                        onAddSong = { navigationCommands.navigateTo(Routes.Search) },
                        onLeave = viewModel::leave,
                        onKick = viewModel::kickParticipant,
                        onBan = viewModel::banParticipant,
                        onMenuChange = viewModel::showParticipantMenu,
                    )
                } else {
                    JamInactiveSetupContent(
                        state = state,
                        onCreate = viewModel::createSession,
                        onJoin = viewModel::joinSession,
                        onSaveName = viewModel::setParticipantName,
                        onOpenSettings = { navigationCommands.navigateTo(Routes.JamSettings) },
                    )
                }
            }
        }
    }
}

@Composable
private fun JamInactiveSetupContent(
    state: JamUiState,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onSaveName: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    // Hero Start Session Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JamCard)
            .border(1.dp, JamCardBorder, RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(JamTeal.copy(alpha = 0.14f))
                .border(1.5.dp, JamTeal.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                imageVector = FeatherIcons.Users,
                contentDescription = "Jam",
                tint = JamTeal,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = "START A LIVE JAM",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
        )
        Text(
            text = "Create a room and share the code with friends so everyone listens in exact sync.",
            color = JamMuted,
            fontSize = 12.sp,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (state.canCreate && !state.isBusy) JamTeal else Color(0xFF1F312D))
                .clickable(enabled = state.canCreate && !state.isBusy, onClick = onCreate),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (state.isBusy) "CREATING ROOM..." else "CREATE JAM ROOM",
                color = if (state.canCreate && !state.isBusy) JamInk else JamMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
            )
        }
    }

    // Join With Code Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JamCard)
            .border(1.dp, JamCardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "JOIN WITH ROOM CODE",
            color = JamAmber,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
        )
        MillenniumTextField(
            state = state.codeInput,
            placeholder = "JAM-XXXX",
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (state.canJoin && !state.isBusy) Color(0xFF162723) else Color(0xFF121A18))
                .border(
                    1.dp,
                    if (state.canJoin && !state.isBusy) JamTeal else JamCardBorder,
                    RoundedCornerShape(12.dp),
                )
                .clickable(enabled = state.canJoin && !state.isBusy, onClick = onJoin),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "JOIN JAM ROOM",
                color = if (state.canJoin && !state.isBusy) JamTeal else JamMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
            )
        }
    }

    // Display Name Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JamCard)
            .border(1.dp, JamCardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        if (state.rivoAccountName.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Joining as ${state.rivoAccountName}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Using your Rivo account",
                        color = JamMuted,
                        fontSize = 11.5.sp,
                    )
                }
                Text(
                    text = "RIVO",
                    color = JamTeal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            JamNameSettingCard(
                customName = state.customName,
                defaultName = state.defaultName,
                onNameSaved = onSaveName,
                enabled = !state.isBusy,
            )
        }
    }

    Spacer(Modifier.height(2.dp))

    // Server Status Row
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E1614))
            .border(1.dp, JamCardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenSettings)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (state.serverConfigured) "Jam Server: ${state.serverHost}" else "Configure Jam Server",
            color = JamMuted,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AppIcon(
            imageVector = FeatherIcons.Settings,
            contentDescription = "Jam Server Settings",
            tint = JamTeal,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun SetupPanel(
    state: JamUiState,
    onMode: (JamSetupMode) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JamInactiveSetupContent(
            state = state,
            onCreate = onCreate,
            onJoin = onJoin,
            onSaveName = {},
            onOpenSettings = {},
        )
    }
}

@Composable
internal fun SessionPanel(
    state: JamUiState,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onLeave: () -> Unit,
    onKick: (String) -> Unit,
    onBan: (String) -> Unit,
    onMenuChange: (String?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JamActiveSessionContent(
            state = state,
            hostLocked = false,
            onToggleHostLock = {},
            currentTrack = null,
            isPlaying = false,
            positionSeconds = 0L,
            durationSeconds = 0L,
            queueCount = 0,
            onCopyCode = onCopy,
            onInviteInChat = {},
            onSyncAudio = onShare,
            onTogglePlay = {},
            onSkipPrev = {},
            onSkipNext = {},
            onAddSong = {},
            onLeave = onLeave,
            onKick = onKick,
            onBan = onBan,
            onMenuChange = onMenuChange,
        )
    }
}

@Composable
internal fun ServerStatus(state: JamUiState, onConfigure: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onConfigure),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (state.serverConfigured) "Jam Server: ${state.serverHost}" else "Configure Jam Server",
            color = JamMuted,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AppIcon(
            imageVector = FeatherIcons.Settings,
            contentDescription = "Jam Server Settings",
            tint = JamTeal,
            modifier = Modifier.size(16.dp),
        )
    }
}
