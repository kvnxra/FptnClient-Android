package org.fptn.vpn.ui

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.ConnectedServer
import org.fptn.vpn.ui.common.ServerDropdown
import org.fptn.vpn.ui.home.HomeDashboard
import org.fptn.vpn.ui.home.TrafficCard
import org.fptn.vpn.ui.theme.FptnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class DashboardInstrumentedTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("screenshots") != "true") return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val screen = instrumentation.uiAutomation.takeScreenshot()
        File(instrumentation.targetContext.cacheDir, "$name.png").outputStream().use {
            screen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        screen.recycle()
    }

    @Test
    fun pickerAndDashboardUseTheServiceState() {
        val german =
            ServerEntity
                .builder()
                .id(1)
                .name("DE-1")
                .countryCode("de")
                .pingMs(48)
                .build()
        val servers =
            listOf(
                ServerEntity.AUTO,
                german,
                ServerEntity
                    .builder()
                    .id(2)
                    .name("NL-2")
                    .countryCode("NL")
                    .pingMs(0)
                    .censured(true)
                    .build(),
                ServerEntity
                    .builder()
                    .id(3)
                    .name("Test")
                    .countryCode("ZZ")
                    .pingMs(-1)
                    .build(),
            )
        var selected by mutableStateOf(german)
        var state by mutableStateOf(ConnectionState.DISCONNECTED)
        val labels =
            mapOf(
                ConnectionState.DISCONNECTED to R.string.disconnected,
                ConnectionState.CONNECTING to R.string.connecting,
                ConnectionState.CONNECTED to R.string.connected,
                ConnectionState.RECONNECTING to R.string.connecting,
                ConnectionState.WAITING_FOR_NETWORK to R.string.waiting_for_network,
                ConnectionState.BLOCKED to R.string.kill_switch_blocked,
            )
        compose.runOnIdle {
            compose.activity.setContent {
                FptnTheme {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            val connected = state == ConnectionState.CONNECTED
                            HomeDashboard(
                                state,
                                false,
                                stringResource(labels.getValue(state)),
                                if (connected) "00:01:23" else null,
                                false,
                                {},
                            ) {
                                if (connected) {
                                    ConnectedServer(servers, german.serverInfo)
                                    TrafficCard("12.4 MB/s", "756 KB/s", "1.2 GB", "58 MB", false, null)
                                } else {
                                    ServerDropdown(servers, selected, { selected = it }, enabled = !state.isActiveState)
                                }
                            }
                        }
                        BottomNavBar(true, false, {}, {}, {}, settingsEnabled = !state.isActiveState)
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("DE").assertIsDisplayed()
        compose.onNodeWithText("DE-1").performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.server_unreachable)).assertIsDisplayed()
        capture("picker")
        compose.onNodeWithText("NL-2").performClick()
        compose.runOnIdle { assertEquals(2, selected.id) }
        for ((next, label) in labels) {
            compose.runOnIdle { state = next }
            compose.onNodeWithText(compose.activity.getString(label)).assertIsDisplayed()
            if (next.isActiveState && next != ConnectionState.CONNECTED) {
                compose.onNodeWithText("NL-2").assertIsNotEnabled()
            }
            if (next == ConnectionState.CONNECTED) {
                compose.onNodeWithText("DE-1").assertIsDisplayed()
                compose.onNodeWithText("12.4 MB/s").assertIsDisplayed()
            }
            capture(next.name)
        }
    }
}
