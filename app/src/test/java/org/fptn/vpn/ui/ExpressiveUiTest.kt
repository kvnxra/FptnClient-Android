package org.fptn.vpn.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.fptn.vpn.R
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.ui.common.BarAction
import org.fptn.vpn.ui.common.BarActions
import org.fptn.vpn.ui.common.countryFlag
import org.fptn.vpn.ui.common.displayServerInfo
import org.fptn.vpn.ui.common.pastedToken
import org.fptn.vpn.ui.common.visibleActions
import org.fptn.vpn.ui.home.Silhouette
import org.fptn.vpn.ui.home.silhouette
import org.fptn.vpn.ui.theme.Appearance
import org.fptn.vpn.ui.theme.ThemeMode
import org.fptn.vpn.ui.theme.amoled
import org.fptn.vpn.ui.theme.darkPalette
import org.fptn.vpn.ui.theme.lightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveUiTest {
    @Test
    fun systemDefaultsAndFallback() {
        val defaults = Appearance()
        assertTrue(defaults.floatingNavigation && defaults.expressiveMotion)
        assertFalse(defaults.useDynamicColors(30))
        assertTrue(defaults.useDynamicColors(31))
        assertFalse(defaults.copy(dynamicColors = false).useDynamicColors(36))
        for (dark in listOf(false, true)) {
            assertEquals(dark, defaults.isDark(dark))
            assertTrue(Appearance(ThemeMode.Dark).isDark(dark))
            assertTrue(Appearance(ThemeMode.Amoled).isDark(dark))
            assertFalse(Appearance(ThemeMode.Light).isDark(dark))
        }
    }

    @Test
    fun legibleFallbackRolesAndBlackSurfaces() {
        val black = darkPalette.amoled()
        assertEquals(Color.Black, black.background)
        assertEquals(Color.Black, black.surface)
        assertEquals(darkPalette.primary, black.primary)
        assertTrue(black.surfaceContainer.luminance() > black.surfaceContainerLow.luminance())
        listOf(lightPalette, darkPalette, black).forEach { it.checkContrast() }
    }

    private fun ColorScheme.checkContrast() {
        fun contrast(
            a: Color,
            b: Color,
            minimum: Double = 4.5,
        ) {
            val x = a.luminance()
            val y = b.luminance()
            val ratio = (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
            assertTrue("Contrast $ratio for $a on $b", ratio >= minimum)
        }
        listOf(surface, surfaceContainerLow, surfaceContainer, surfaceContainerHigh).forEach {
            contrast(onSurface, it)
            contrast(onSurfaceVariant, it)
            contrast(primary, it)
            contrast(error, it)
            contrast(outline, it, 3.0)
        }
        contrast(onPrimary, primary)
        contrast(onPrimaryContainer, primaryContainer)
        contrast(onSecondaryContainer, secondaryContainer)
        contrast(onTertiaryContainer, tertiaryContainer)
        contrast(onError, error)
        contrast(onErrorContainer, errorContainer)
    }

    @Test
    fun allStatesHaveTheExpectedMotion() {
        val states =
            mapOf(
                ConnectionState.DISCONNECTED to Silhouette.Off,
                ConnectionState.CONNECTING to Silhouette.Pending,
                ConnectionState.RECONNECTING to Silhouette.Pending,
                ConnectionState.CONNECTED to Silhouette.Connected,
                ConnectionState.WAITING_FOR_NETWORK to Silhouette.Waiting,
                ConnectionState.BLOCKED to Silhouette.Blocked,
            )
        assertEquals(ConnectionState.entries.toSet(), states.keys)
        states.forEach { (state, shape) ->
            assertEquals(shape, state.silhouette())
            assertEquals(state != ConnectionState.DISCONNECTED, state.isActiveState)
        }
        assertEquals(3_000, Silhouette.Pending.periodMillis)
        assertEquals(24_000, Silhouette.Connected.periodMillis)
        listOf(Silhouette.Off, Silhouette.Waiting, Silhouette.Blocked).forEach { assertEquals(0, it.periodMillis) }
    }

    @Test
    fun shareIsAnOptionalAction() {
        assertTrue(Appearance().showShareAction)
        assertEquals(BarAction.entries, visibleActions(true))
        assertEquals(listOf(BarAction.Home, BarAction.Settings), visibleActions(false))
    }

    @Test
    fun onlyShippedFlagsAreUsed() {
        assertEquals(R.drawable.fptn_flag_de, countryFlag(" de "))
        assertEquals(R.drawable.fptn_flag_in, countryFlag("in"))
        for (invalid in listOf(null, "Auto", "", "ZZ", "deu")) assertNull(countryFlag(invalid))
    }

    @Test
    fun guardedNavigationAndShare() {
        val events = mutableListOf<BarAction>()

        fun bar(
            home: Boolean,
            settings: Boolean,
            homeEnabled: Boolean,
            settingsEnabled: Boolean,
        ) = BarActions(
            home,
            settings,
            homeEnabled,
            settingsEnabled,
            { events.add(BarAction.Home) },
            { events.add(BarAction.Settings) },
            { events.add(BarAction.Share) },
        )
        val active = bar(true, false, true, false)
        val checking = bar(false, false, false, false)
        for (nav in listOf(active, checking)) {
            assertFalse(nav.enabled(BarAction.Settings))
            assertFalse(nav.selected(BarAction.Share))
            BarAction.entries.forEach(nav::click)
        }
        assertEquals(listOf(BarAction.Share, BarAction.Share), events)
        events.clear()
        val child = bar(false, false, true, true)
        assertTrue(child.selected(BarAction.Settings))
        child.click(BarAction.Settings)
        val settings = bar(false, true, true, true)
        settings.click(BarAction.Settings)
        settings.click(BarAction.Home)
        assertEquals(listOf(BarAction.Settings, BarAction.Home), events)
    }

    @Test
    fun clipboardAndServerDisplay() {
        assertNull(pastedToken(null))
        assertNull(pastedToken("other:"))
        assertEquals("fptn:", pastedToken(" fptn: "))
        assertEquals("fptnb:", pastedToken("fptnb:"))
        assertEquals("Auto", "Auto".displayServerInfo())
        assertEquals("Name DE", "Name \uD83C\uDDE9\uD83C\uDDEA".displayServerInfo())
    }
}
