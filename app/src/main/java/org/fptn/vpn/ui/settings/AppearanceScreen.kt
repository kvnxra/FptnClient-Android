package org.fptn.vpn.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.RadioRow
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SwitchRow
import org.fptn.vpn.ui.theme.LocalAppearance
import org.fptn.vpn.ui.theme.ThemeMode

internal val ThemeMode.label: Int
    get() =
        when (this) {
            ThemeMode.System -> R.string.theme_system
            ThemeMode.Light -> R.string.theme_light
            ThemeMode.Dark -> R.string.theme_dark
            ThemeMode.Amoled -> R.string.theme_amoled
        }

@Composable
fun AppearanceScreen(
    onNavigateHome: () -> Unit,
    onNavigateSettings: () -> Unit,
) {
    val store = LocalAppearance.current
    val current = store.value
    var share by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ScreenTitle(stringResource(R.string.appearance))
            SectionTitle(stringResource(R.string.appearance_theme))
            SettingsGroup(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    RadioRow(
                        label = stringResource(mode.label),
                        selected = mode == current.theme,
                        onSelect = { store.update(current.copy(theme = mode)) },
                    )
                }
            }
            SettingsGroup(Modifier.padding(top = 24.dp)) {
                SwitchRow(
                    text = stringResource(R.string.dynamic_colors),
                    description = stringResource(R.string.dynamic_colors_info),
                    checked = current.useDynamicColors(Build.VERSION.SDK_INT),
                    enabled = Build.VERSION.SDK_INT >= 31,
                    onCheckedChange = { store.update(current.copy(dynamicColors = it)) },
                )
                SwitchRow(
                    text = stringResource(R.string.floating_navigation),
                    checked = current.floatingNavigation,
                    onCheckedChange = { store.update(current.copy(floatingNavigation = it)) },
                )
                SwitchRow(
                    text = stringResource(R.string.expressive_motion),
                    checked = current.expressiveMotion,
                    onCheckedChange = { store.update(current.copy(expressiveMotion = it)) },
                )
            }
        }
        BottomNavBar(
            isHomeScreen = false,
            isSettingsScreen = false,
            onNavigateHome = onNavigateHome,
            onNavigateSettings = onNavigateSettings,
            onShare = { share = true },
        )
    }
    if (share) ShareDialog { share = false }
}
