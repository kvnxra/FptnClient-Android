package org.fptn.vpn.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.PageHeader
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SwitchRow
import org.fptn.vpn.ui.theme.Appearance
import org.fptn.vpn.ui.theme.LocalAppearance
import org.fptn.vpn.ui.theme.ThemeMode
import org.fptn.vpn.ui.theme.amoled
import org.fptn.vpn.ui.theme.appearancePalette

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
            PageHeader(stringResource(R.string.appearance))
            SectionTitle(stringResource(R.string.appearance_theme))
            ThemePicker(current) { store.update(current.copy(theme = it)) }
            SettingsGroup(Modifier.padding(top = 24.dp)) {
                SwitchRow(
                    text = stringResource(R.string.dynamic_colors),
                    description =
                        if (Build.VERSION.SDK_INT <
                            31
                        ) {
                            stringResource(R.string.dynamic_colors_info)
                        } else {
                            null
                        },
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
                SwitchRow(
                    text = stringResource(R.string.show_share_action),
                    checked = current.showShareAction,
                    onCheckedChange = { store.update(current.copy(showShareAction = it)) },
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

@Composable
private fun ThemePicker(
    appearance: Appearance,
    onSelect: (ThemeMode) -> Unit,
) {
    val light = appearancePalette(false, appearance.dynamicColors)
    val dark = appearancePalette(true, appearance.dynamicColors)
    val black = remember(dark) { dark.amoled() }
    val density = LocalDensity.current
    val width = LocalWindowInfo.current.containerSize.width / density.density
    val columns = if (width / density.fontScale >= 400) 4 else 2
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeMode.entries.chunked(columns).forEach { modes ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                modes.forEach { mode ->
                    val selected = appearance.theme == mode
                    val colors = MaterialTheme.colorScheme
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        Modifier
                            .weight(
                                1f,
                            ).clip(shape)
                            .selectable(selected, role = Role.RadioButton) { onSelect(mode) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(116.dp).clip(shape).border(
                                if (selected) 3.dp else 1.dp,
                                if (selected) colors.primary else colors.outlineVariant,
                                shape,
                            ),
                        ) {
                            val palette =
                                when (mode) {
                                    ThemeMode.Dark -> dark
                                    ThemeMode.Amoled -> black
                                    else -> light
                                }
                            Miniature(palette, appearance)
                            if (mode == ThemeMode.System) {
                                Box(
                                    Modifier.matchParentSize().drawWithContent {
                                        clipRect(left = size.width / 2f) { this@drawWithContent.drawContent() }
                                    },
                                ) { Miniature(dark, appearance) }
                            }
                            if (selected) {
                                Icon(
                                    painterResource(R.drawable.fptn_ms_check),
                                    null,
                                    Modifier
                                        .align(
                                            Alignment.TopEnd,
                                        ).padding(6.dp)
                                        .background(colors.primary, CircleShape)
                                        .padding(3.dp)
                                        .size(16.dp),
                                    tint = colors.onPrimary,
                                )
                            }
                        }
                        Text(
                            stringResource(mode.label),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            color = if (selected) colors.primary else colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Miniature(
    colors: ColorScheme,
    appearance: Appearance,
) {
    val floating = appearance.floatingNavigation
    Column(
        Modifier.fillMaxSize().background(colors.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Icon(
            painterResource(R.drawable.fptn_ms_power_settings_new),
            null,
            Modifier.background(colors.primary, CircleShape).padding(10.dp).size(20.dp),
            tint = colors.onPrimary,
        )
        Spacer(
            Modifier
                .padding(
                    vertical = 10.dp,
                ).fillMaxWidth(0.78f)
                .height(12.dp)
                .background(colors.surfaceContainerHigh, CircleShape),
        )
        Row(
            Modifier
                .padding(if (floating) 6.dp else 0.dp)
                .fillMaxWidth()
                .height(18.dp)
                .background(colors.surfaceContainerHigh, if (floating) CircleShape else RectangleShape),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(if (appearance.showShareAction) 3 else 2) { index ->
                Spacer(
                    Modifier
                        .size(if (index == 0) 12.dp else 5.dp, 5.dp)
                        .background(if (index == 0) colors.primary else colors.outline, CircleShape),
                )
            }
        }
    }
}
