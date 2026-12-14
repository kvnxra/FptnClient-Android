package org.fptn.vpn.ui

import android.content.Context
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import org.fptn.vpn.ui.theme.Appearance
import org.fptn.vpn.ui.theme.AppearanceStore
import org.fptn.vpn.ui.theme.ThemeMode
import org.fptn.vpn.ui.theme.amoled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppearanceInstrumentedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun appearanceSurvivesReopeningAndUpgradesWithShareVisible() {
        val name = "appearance_test"
        val file = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        try {
            file.edit().clear().commit()
            val store = AppearanceStore(file)
            assertEquals(Appearance(), store.value)
            assertTrue(store.value.showShareAction)
            file.edit().putString("theme", "Dark").commit()
            val upgraded = AppearanceStore(file)
            assertTrue(upgraded.value.showShareAction)
            val changed = Appearance(ThemeMode.Amoled, false, false, false, showShareAction = false)
            upgraded.update(changed)
            assertEquals(changed, AppearanceStore(file).value)
            assertEquals(
                setOf("theme", "dynamic_colors", "floating_navigation", "expressive_motion", "show_share_action"),
                file.all.keys,
            )
            file.edit().putString("theme", "unknown").apply()
            assertEquals(ThemeMode.System, AppearanceStore(file).value.theme)
        } finally {
            context.deleteSharedPreferences(name)
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 31)
    fun dynamicAccentsAndReadableTextSurviveAmoled() {
        val dark = dynamicDarkColorScheme(context)
        val amoled = dark.amoled()
        assertEquals(dark.primary, amoled.primary)
        assertEquals(Color.Black, amoled.background)
        for (scheme in listOf(dynamicLightColorScheme(context), dark, amoled)) {
            for (background in listOf(scheme.background, scheme.surfaceContainer, scheme.surfaceContainerLow)) {
                for (foreground in listOf(scheme.onSurface, scheme.onSurfaceVariant, scheme.primary, scheme.error)) {
                    val x = foreground.luminance()
                    val y = background.luminance()
                    assertTrue((maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) >= 4.5)
                }
            }
        }
    }
}
