package org.fptn.vpn.ui.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.ui.theme.LocalAppearance

internal enum class BarAction(
    val label: Int,
    val icon: Int,
) {
    Home(R.string.menu_home, R.drawable.ic_baseline_home_24),
    Settings(R.string.menu_settings, R.drawable.ic_baseline_settings_24),
    Share(R.string.menu_share, R.drawable.ic_baseline_share_24),
}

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
    val floating = LocalAppearance.current.value.floatingNavigation
    val showLabels = LocalConfiguration.current.screenWidthDp / density.fontScale >= 340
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
                modifier.padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(28.dp))
            } else {
                modifier
            },
        windowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        BarAction.entries.forEach { action ->
            val title = stringResource(action.label)
            NavigationBarItem(
                selected = actions.selected(action),
                enabled = actions.enabled(action),
                onClick = { actions.click(action) },
                icon = {
                    Icon(painterResource(action.icon), if (showLabels) null else title, Modifier.size(24.dp))
                },
                label =
                    if (showLabels) {
                        { Text(title) }
                    } else {
                        null
                    },
            )
        }
    }
}
