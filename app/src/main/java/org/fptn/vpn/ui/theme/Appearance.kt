package org.fptn.vpn.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

enum class ThemeMode {
    System,
    Light,
    Dark,
    Amoled,
}

data class Appearance(
    val theme: ThemeMode = ThemeMode.System,
    val dynamicColors: Boolean = true,
    val floatingNavigation: Boolean = true,
    val expressiveMotion: Boolean = true,
    val showShareAction: Boolean = true,
) {
    fun isDark(systemDark: Boolean): Boolean =
        when (theme) {
            ThemeMode.System -> systemDark
            ThemeMode.Light -> false
            ThemeMode.Dark, ThemeMode.Amoled -> true
        }

    fun useDynamicColors(api: Int): Boolean = dynamicColors && api >= 31
}

// Deliberately separate from the preferences read by SettingsBackupManager.
class AppearanceStore(
    private val preferences: SharedPreferences,
) {
    constructor(context: Context) : this(context.getSharedPreferences("appearance", Context.MODE_PRIVATE))

    var value by mutableStateOf(
        Appearance(
            theme = ThemeMode.entries.find { it.name == preferences.getString("theme", null) } ?: ThemeMode.System,
            dynamicColors = preferences.getBoolean("dynamic_colors", true),
            floatingNavigation = preferences.getBoolean("floating_navigation", true),
            expressiveMotion = preferences.getBoolean("expressive_motion", true),
            showShareAction = preferences.getBoolean("show_share_action", true),
        ),
    )
        private set

    fun update(next: Appearance) {
        preferences
            .edit()
            .putString("theme", next.theme.name)
            .putBoolean("dynamic_colors", next.dynamicColors)
            .putBoolean("floating_navigation", next.floatingNavigation)
            .putBoolean("expressive_motion", next.expressiveMotion)
            .putBoolean("show_share_action", next.showShareAction)
            .apply()
        value = next
    }
}

val LocalAppearance = staticCompositionLocalOf<AppearanceStore> { error("FptnTheme required") }
