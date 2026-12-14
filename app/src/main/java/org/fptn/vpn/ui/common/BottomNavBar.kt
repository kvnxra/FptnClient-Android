package org.fptn.vpn.ui.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fptn.vpn.R
import org.fptn.vpn.ui.theme.LocalAppearance

internal enum class BarAction(
    val label: Int,
    val icon: Int,
) {
    Home(R.string.menu_home, R.drawable.fptn_ms_home),
    Settings(R.string.menu_settings, R.drawable.fptn_ms_settings),
    Share(R.string.menu_share, R.drawable.fptn_ms_share),
}

internal fun visibleActions(showShareAction: Boolean): List<BarAction> =
    if (showShareAction) BarAction.entries else listOf(BarAction.Home, BarAction.Settings)

internal class BarActions(
    private val isHome: Boolean,
    private val isSettings: Boolean,
    private val homeEnabled: Boolean,
    private val settingsEnabled: Boolean,
    private val onHome: () -> Unit,
    private val onSettings: () -> Unit,
    private val onShare: () -> Unit,
) {
    fun selected(action: BarAction): Boolean = action == if (isHome) BarAction.Home else BarAction.Settings

    fun enabled(action: BarAction): Boolean =
        when (action) {
            BarAction.Home -> homeEnabled
            BarAction.Settings -> settingsEnabled
            BarAction.Share -> true
        }

    fun click(action: BarAction) {
        if (!enabled(action)) return
        // Settings stays selected on its subpages, where tapping it returns to Settings.
        when (action) {
            BarAction.Home -> if (!isHome) onHome()
            BarAction.Settings -> if (!isSettings) onSettings()
            BarAction.Share -> onShare()
        }
    }
}

@Composable
fun BottomNavBar(
    isHomeScreen: Boolean,
    isSettingsScreen: Boolean,
    onNavigateHome: () -> Unit,
    onNavigateSettings: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    homeEnabled: Boolean = true,
    settingsEnabled: Boolean = true,
) {
    val density = LocalDensity.current
    if (WindowInsets.ime.getBottom(density) > 0) return
    val appearance = LocalAppearance.current.value
    val floating = appearance.floatingNavigation
    val items = visibleActions(appearance.showShareAction)
    val width = LocalWindowInfo.current.containerSize.width / density.density - if (floating) 32 else 0
    val showAll = width / items.size / density.fontScale >= 96f
    val palette = MaterialTheme.colorScheme
    val actions =
        BarActions(
            isHomeScreen,
            isSettingsScreen,
            homeEnabled,
            settingsEnabled,
            onNavigateHome,
            onNavigateSettings,
            onShare,
        )
    NavigationBar(
        modifier =
            if (floating) {
                modifier.padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(32.dp))
            } else {
                modifier
            },
        windowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        items.forEach { action ->
            val title = stringResource(action.label)
            val selected = actions.selected(action)
            NavigationBarItem(
                selected = selected,
                colors =
                    NavigationBarItemDefaults.colors(
                        indicatorColor = palette.primaryContainer,
                        selectedIconColor = palette.onPrimaryContainer,
                        selectedTextColor = palette.primary,
                    ),
                enabled = actions.enabled(action),
                onClick = { actions.click(action) },
                icon = {
                    Icon(painterResource(action.icon), if (showAll || selected) null else title, Modifier.size(24.dp))
                },
                label =
                    if (showAll || selected) {
                        {
                            BasicText(
                                text = title,
                                modifier = Modifier.padding(horizontal = 4.dp),
                                style =
                                    MaterialTheme.typography.labelMedium.copy(
                                        color = LocalContentColor.current,
                                        textAlign = TextAlign.Center,
                                    ),
                                maxLines = 1,
                                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp),
                            )
                        }
                    } else {
                        null
                    },
            )
        }
    }
}
