package org.spotube.spotube.modules.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.spotube.NavigationItem
import org.spotube.spotube.bottombarTabs
import org.spotube.spotube.core.navigation.NavigationState
import org.spotube.spotube.core.navigation.Navigator
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.downloads.DownloadBadgeIndicator

private val RivoTeal = Color(0xFF17A398)
private val RivoInk = Color(0xFF0B1110)

@Composable
fun AppBottombar(
    navigator: Navigator,
    navigationState: NavigationState,
    modifier: Modifier = Modifier,
    libraryBadge: @Composable () -> Unit = { DownloadBadgeIndicator() }
) {
    val navInsets = WindowInsets.navigationBars.asPaddingValues()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.colors.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(RivoInk)
                .padding(top = 1.5.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .padding(bottom = navInsets.calculateBottomPadding()),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bottombarTabs.filterIsInstance<NavigationItem.Tab<*>>()
                .forEach { tab ->
                    val selected = navigationState.topLevelRoute == tab.route
                    val title = stringResource(tab.title)
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) RivoTeal else Color.Transparent,
                        animationSpec = tween(durationMillis = 180),
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) RivoInk else AppTheme.colors.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 180),
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .clickable { navigator.navigate(tab.route) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box {
                            AppIcon(
                                imageVector = tab.icon,
                                contentDescription = title,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            if (tab.route == Routes.Library || tab.route == Routes.Vault) {
                                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                                    libraryBadge()
                                }
                            }
                        }
                        Text(
                            text = title,
                            color = contentColor,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
        }
    }
}
