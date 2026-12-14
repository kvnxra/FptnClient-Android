package org.fptn.vpn.ui

import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.theme.AppearanceStore
import org.fptn.vpn.ui.theme.FptnTheme
import org.fptn.vpn.ui.theme.LocalAppearance
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationInstrumentedTest : ComposeUiTest() {
    @Test
    fun bothBarsRespectShareVisibilityAndNestedSettingsReselection() {
        val name = "test_navigation"
        val file = activity.getSharedPreferences(name, Context.MODE_PRIVATE)
        val store = AppearanceStore(file)
        val events = mutableListOf<String>()

        fun item(id: Int) = activity.getString(id).let { compose.onNode(hasText(it) or hasContentDescription(it)) }

        try {
            compose.runOnIdle {
                activity.setContent {
                    FptnTheme {
                        CompositionLocalProvider(LocalAppearance provides store) {
                            BottomNavBar(
                                isHomeScreen = false,
                                isSettingsScreen = false,
                                homeEnabled = false,
                                onNavigateHome = { events.add("home") },
                                onNavigateSettings = { events.add("settings") },
                                onShare = { events.add("share") },
                            )
                        }
                    }
                }
            }
            for (floating in listOf(true, false)) {
                compose.runOnIdle {
                    store.update(store.value.copy(floatingNavigation = floating, showShareAction = true))
                }
                item(R.string.menu_share).performClick()
                compose.runOnIdle { store.update(store.value.copy(showShareAction = false)) }
                item(R.string.menu_share).assertDoesNotExist()
                item(R.string.menu_home).assertIsNotEnabled()
                item(R.string.menu_settings).performClick()
            }
            compose.runOnIdle { assertEquals(listOf("share", "settings", "share", "settings"), events) }
        } finally {
            activity.deleteSharedPreferences(name)
        }
    }
}
