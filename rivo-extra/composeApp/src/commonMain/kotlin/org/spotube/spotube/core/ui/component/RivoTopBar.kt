package org.spotube.spotube.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.core.ui.theming.AppIcon
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Activity
import compose.icons.feathericons.Menu
import compose.icons.feathericons.MessageSquare
import compose.icons.feathericons.Moon
import compose.icons.feathericons.Music
import compose.icons.feathericons.Radio
import compose.icons.feathericons.Search
import compose.icons.feathericons.Settings
import compose.icons.feathericons.Shield
import compose.icons.feathericons.Sun
import compose.icons.feathericons.User
import compose.icons.feathericons.Users
import compose.icons.feathericons.X
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.rivo.RivoConnectService
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.modules.settings.Theme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.yield

object RivoTopBarSearchBridge {
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _focusRequested = MutableStateFlow(false)
    val focusRequested = _focusRequested.asStateFlow()

    fun setQuery(value: String) {
        _query.value = value
    }

    fun requestFocus() {
        _focusRequested.value = true
    }

    fun consumeFocusRequest() {
        _focusRequested.value = false
    }
}

private val RivoTeal = Color(0xFF17A398)
private val RivoAmber = Color(0xFFF59E0B)
private val RivoSky = Color(0xFF38BDF8)
private val RivoInk = Color(0xFF0E1012)

@Composable
fun RivoTopBar(
    navigationCommands: NavigationCommands,
    modifier: Modifier = Modifier,
    isOnSearchScreen: Boolean = false,
    showSearchBar: Boolean = true,
    settingsRepository: SettingsRepository = koinInject(),
    rivoConnectService: RivoConnectService = koinInject(),
) {
    val statusInsets = WindowInsets.statusBars.asPaddingValues()
    val settings by settingsRepository.userSettings.collectAsStateWithLifecycle(initialValue = null)
    val profile by rivoConnectService.profile.collectAsStateWithLifecycle()
    val conversations by rivoConnectService.conversations.collectAsStateWithLifecycle()
    val totalUnread = remember(conversations) { conversations.sumOf { it.unreadCount } }
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val isDark = settings?.theme != Theme.LIGHT

    val fieldBg = AppTheme.colors.surfaceContainer
    val fieldBorder = AppTheme.colors.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)
    val subtleText = AppTheme.colors.onSurfaceVariant
    val primaryText = AppTheme.colors.onSurface

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appBackground()
                .padding(
                    top = statusInsets.calculateTopPadding() + 6.dp,
                    bottom = 6.dp,
                    start = 12.dp,
                    end = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Left: RIVO Logo + Wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { navigationCommands.navigateTo(Routes.Home) },
            ) {
                RivoLogo(size = 26.dp, showText = false)
                Text(
                    text = "RIVO",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = primaryText,
                )
            }

            // Center: Search Bar (hidden on screens like Quran that have their own dedicated search)
            if (!showSearchBar) {
                Box(modifier = Modifier.weight(1f))
            } else {
                val topBarQuery by RivoTopBarSearchBridge.query.collectAsStateWithLifecycle()
                if (!isOnSearchScreen) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(fieldBg)
                            .border(1.dp, fieldBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                RivoTopBarSearchBridge.requestFocus()
                                navigationCommands.navigateTo(Routes.Search)
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppIcon(
                            imageVector = FeatherIcons.Search,
                            contentDescription = "Search",
                            tint = subtleText,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = topBarQuery.ifBlank { "Search songs, artists..." },
                            fontSize = 12.sp,
                            color = if (topBarQuery.isBlank()) subtleText else primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    val focusRequested by RivoTopBarSearchBridge.focusRequested.collectAsStateWithLifecycle()
                    val focusRequester = remember { FocusRequester() }
                    val keyboardController = LocalSoftwareKeyboardController.current
                    var textFieldValue by remember {
                        mutableStateOf(
                            TextFieldValue(text = topBarQuery, selection = TextRange(topBarQuery.length))
                        )
                    }
                    LaunchedEffect(topBarQuery) {
                        if (textFieldValue.text != topBarQuery) {
                            textFieldValue = TextFieldValue(
                                text = topBarQuery,
                                selection = TextRange(topBarQuery.length),
                            )
                        }
                    }
                    LaunchedEffect(focusRequested) {
                        if (focusRequested) {
                            yield()
                            runCatching { focusRequester.requestFocus() }
                            keyboardController?.show()
                            RivoTopBarSearchBridge.consumeFocusRequest()
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(fieldBg)
                            .border(1.dp, RivoTeal.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppIcon(
                            imageVector = FeatherIcons.Search,
                            contentDescription = "Search",
                            tint = RivoTeal,
                            modifier = Modifier.size(14.dp),
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (textFieldValue.text.isEmpty()) {
                                Text(
                                    text = "Search songs, artists...",
                                    fontSize = 12.sp,
                                    color = subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { nextValue ->
                                    textFieldValue = nextValue
                                    RivoTopBarSearchBridge.setQuery(nextValue.text)
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = primaryText,
                                    fontSize = 12.sp,
                                ),
                                cursorBrush = SolidColor(RivoTeal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        if (topBarQuery.isNotEmpty()) {
                            AppIcon(
                                imageVector = FeatherIcons.X,
                                contentDescription = "Clear search",
                                tint = subtleText,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { RivoTopBarSearchBridge.setQuery("") },
                            )
                        }
                    }
                }
            }

            // Right: Direct Messages Chat icon with Unread Badge
            Box(
                modifier = Modifier
                    .size(34.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(fieldBg)
                        .border(1.dp, fieldBorder, RoundedCornerShape(9.dp))
                        .clickable { navigationCommands.navigateTo(Routes.RivoChat) },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = FeatherIcons.MessageSquare,
                        contentDescription = "Direct Messages",
                        tint = RivoTeal,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (totalUnread > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (totalUnread > 9) "9+" else totalUnread.toString(),
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }

            // Right: 3-lines Menu Icon
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (menuOpen) RivoTeal.copy(alpha = 0.16f) else fieldBg)
                    .border(
                        1.dp,
                        if (menuOpen) RivoTeal else fieldBorder,
                        RoundedCornerShape(9.dp),
                    )
                    .clickable { menuOpen = !menuOpen },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = FeatherIcons.Menu,
                    contentDescription = "Rivo Menu",
                    tint = if (menuOpen) RivoTeal else if (isDark) Color.White else RivoInk,
                    modifier = Modifier.size(17.dp),
                )
            }

            // Right: Circular User Avatar -> Profile (exact match to Rivo video top bar!)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(fieldBg)
                    .border(1.2.dp, RivoTeal.copy(alpha = 0.7f), CircleShape)
                    .clickable { navigationCommands.navigateTo(Routes.RivoProfile) },
                contentAlignment = Alignment.Center,
            ) {
                val avatarUrl = profile?.resolvedAvatar?.ifBlank { settings?.rivoUserAvatar.orEmpty() }
                    ?: settings?.rivoUserAvatar.orEmpty()
                if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Profile",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(30.dp).clip(CircleShape),
                    )
                } else {
                    Text(
                        text = (profile?.name?.ifBlank { settings?.rivoUserName } ?: settings?.rivoUserName)
                            ?.firstOrNull()?.uppercase() ?: "R",
                        color = RivoTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        // Anchored Top-Right Dropdown Menu (matching Rivo video exactly)
        if (menuOpen) {
            val topOffsetPx = with(density) {
                (statusInsets.calculateTopPadding() + 52.dp).roundToPx()
            }
            val endOffsetPx = with(density) { (-12).dp.roundToPx() }
            val menuBg = if (isDark) Color(0xFF14181B) else Color.White
            val menuBorder = if (isDark) Color(0xFF283036) else Color(0xFFD5DCE1)
            val dividerColor = if (isDark) Color(0xFF22292E) else Color(0xFFE6EAEE)
            val titleColor = if (isDark) Color.White else RivoInk

            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(endOffsetPx, topOffsetPx),
                onDismissRequest = { menuOpen = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(236.dp)
                        .shadow(16.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(menuBg)
                        .border(1.2.dp, menuBorder, RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "RIVO MENU",
                            color = RivoTeal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { menuOpen = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                imageVector = FeatherIcons.X,
                                contentDescription = "Close menu",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    RivoMenuSectionLabel("COMMUNITY & LIVE")
                    RivoMenuItem("Friend Activity", FeatherIcons.Users, RivoTeal, titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.RivoFriends)
                    }
                    RivoMenuItem("Jam Session", FeatherIcons.Radio, RivoAmber, titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.Jam)
                    }
                    RivoMenuItem("Community Chat", FeatherIcons.MessageSquare, RivoSky, titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.RivoChat)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    RivoMenuSectionLabel("LIBRARY")
                    RivoMenuItem("Profile", FeatherIcons.User, RivoTeal, titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.RivoProfile)
                    }
                    RivoMenuItem("Listening Activity", FeatherIcons.Activity, RivoAmber, titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.RivoStats)
                    }
                    RivoMenuItem("Library", FeatherIcons.Music, Color(0xFF10B981), titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.Library)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    RivoMenuSectionLabel("PREFERENCES")
                    RivoMenuItem(
                        label = if (isDark) "Light Theme" else "Dark Theme",
                        icon = if (isDark) FeatherIcons.Sun else FeatherIcons.Moon,
                        tint = RivoAmber,
                        textColor = titleColor,
                    ) {
                        menuOpen = false
                        scope.launch {
                            settings?.let { current ->
                                settingsRepository.updateSettings(
                                    current.copy(theme = if (isDark) Theme.LIGHT else Theme.DARK)
                                )
                            }
                        }
                    }
                    RivoMenuItem("Settings", FeatherIcons.Settings, Color(0xFF94A3B8), titleColor) {
                        menuOpen = false
                        navigationCommands.navigateTo(Routes.Settings)
                    }
                    if (profile?.isAdmin == true || profile?.role?.lowercase() == "admin") {
                        RivoMenuItem("Admin Portal", FeatherIcons.Shield, Color(0xFFEF4444), titleColor) {
                            menuOpen = false
                            navigationCommands.navigateTo(Routes.RivoAdmin)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp)
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    // Footer Badge matching video
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(RivoTeal.copy(alpha = 0.14f))
                                .border(1.dp, RivoTeal.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Rivo Extra",
                                color = RivoTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        Text(
                            text = "Play Music Streaming",
                            color = Color(0xFF6B7F7A),
                            fontSize = 9.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RivoMenuSectionLabel(title: String) {
    Text(
        text = title,
        color = Color(0xFF6B7F7A),
        fontSize = 9.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun RivoMenuItem(
    label: String,
    icon: ImageVector,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(tint.copy(alpha = 0.14f))
                .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
