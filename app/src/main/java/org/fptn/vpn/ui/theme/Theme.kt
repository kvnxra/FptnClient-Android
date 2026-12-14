package org.fptn.vpn.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.MotionDurationScale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import org.fptn.vpn.ui.common.findActivity

internal val darkPalette =
    darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B),
        onPrimaryContainer = Color(0xFFEADDFF),
        background = Color(0xFF141218),
        surface = Color(0xFF141218),
        onSurface = Color(0xFFE6E0E9),
        onSurfaceVariant = Color(0xFFCAC4D0),
        surfaceContainerLow = Color(0xFF1D1B20),
        surfaceContainer = Color(0xFF211F26),
        surfaceContainerHigh = Color(0xFF2B2930),
        outline = Color(0xFF938F99),
        outlineVariant = Color(0xFF49454F),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )

internal val lightPalette =
    lightColorScheme(
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF21005D),
        background = Color(0xFFFDF8FD),
        surface = Color(0xFFFDF8FD),
        onSurface = Color(0xFF1D1B20),
        onSurfaceVariant = Color(0xFF49454F),
        surfaceContainerLow = Color(0xFFF7F2FA),
        surfaceContainer = Color(0xFFF1ECF5),
        surfaceContainerHigh = Color(0xFFEBE6EF),
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
    )

internal fun ColorScheme.amoled(): ColorScheme =
    copy(
        background = Color(0xFF000000),
        surface = Color(0xFF000000),
        surfaceDim = Color(0xFF000000),
        surfaceBright = Color(0xFF28262D),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF111015),
        surfaceContainer = Color(0xFF1A191F),
        surfaceContainerHigh = Color(0xFF24232A),
        surfaceContainerHighest = Color(0xFF302E36),
        onSurface = Color(0xFFF0ECF4),
        onSurfaceVariant = Color(0xFFC8C3D0),
        outline = Color(0xFF938F99),
        outlineVariant = Color(0xFF45434C),
    )

private val appTypography =
    Typography().let { base ->
        Typography(
            headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Medium),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Medium),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Medium),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Normal),
            labelMedium = base.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        )
    }

@Composable
internal fun appearancePalette(
    dark: Boolean,
    dynamic: Boolean,
): ColorScheme {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, dark, dynamic) {
        when {
            Build.VERSION.SDK_INT >= 31 && dynamic ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dark -> darkPalette
            else -> lightPalette
        }
    }
}

internal val LocalMotionScale = compositionLocalOf { 0f }

@Composable
fun FptnTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { AppearanceStore(context) }
    val appearance = store.value
    val dark = appearance.isDark(isSystemInDarkTheme())
    val palette = appearancePalette(dark, appearance.useDynamicColors(Build.VERSION.SDK_INT))
    val colors =
        remember(palette, appearance.theme) {
            if (appearance.theme == ThemeMode.Amoled) palette.amoled() else palette
        }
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
    var systemScale by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val duration = coroutineContext[MotionDurationScale]
        snapshotFlow { duration?.scaleFactor ?: 1f }.collect { systemScale = it }
    }
    CompositionLocalProvider(
        LocalAppearance provides store,
        LocalMotionScale provides if (appearance.expressiveMotion) systemScale else 0f,
    ) {
        MaterialTheme(colorScheme = colors, typography = appTypography) {
            Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
                Box(Modifier.safeDrawingPadding()) { content() }
            }
        }
    }
}
