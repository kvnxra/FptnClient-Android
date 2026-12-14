package org.fptn.vpn.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import org.fptn.vpn.ui.common.findActivity

internal val darkPalette =
    darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE6E0E9),
        surface = Color(0xFF141218),
        surfaceContainer = Color(0xFF211F26),
        onSurface = Color(0xFFE6E0E9),
        onSurfaceVariant = Color(0xFFCAC4D0),
        error = Color(0xFFFFB4AB),
    )

internal val lightPalette =
    lightColorScheme(
        primary = Color(0xFF65558F),
        onPrimary = Color.White,
        background = Color(0xFFFFFBFE),
        onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFFFBFE),
        surfaceContainer = Color(0xFFF3EDF7),
        onSurface = Color(0xFF1D1B20),
        onSurfaceVariant = Color(0xFF49454F),
        error = Color(0xFFBA1A1A),
    )

internal fun ColorScheme.amoled(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceBright = Color(0xFF38343E),
        surfaceContainerLowest = Color(0xFF08070A),
        surfaceContainerLow = Color(0xFF100F13),
        surfaceContainer = Color(0xFF17151B),
        surfaceContainerHigh = Color(0xFF242128),
        surfaceContainerHighest = Color(0xFF302D35),
    )

@Composable
fun FptnTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { AppearanceStore(context) }
    val appearance = store.value
    val dark = appearance.isDark(isSystemInDarkTheme())
    val palette =
        when {
            Build.VERSION.SDK_INT >= 31 && appearance.useDynamicColors(Build.VERSION.SDK_INT) ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dark -> darkPalette
            else -> lightPalette
        }
    val colors = if (appearance.theme == ThemeMode.Amoled) palette.amoled() else palette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            context.findActivity()?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    CompositionLocalProvider(LocalAppearance provides store) {
        MaterialTheme(colorScheme = colors) {
            Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
                androidx.compose.foundation.layout
                    .Box(Modifier.safeDrawingPadding()) { content() }
            }
        }
    }
}
