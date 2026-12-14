package org.fptn.vpn.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import org.fptn.vpn.R
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.ui.common.CheckRow
import org.fptn.vpn.ui.common.RadioRow
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.SwitchRow
import org.fptn.vpn.ui.experimentalsettings.DiscreteSeekBar
import org.fptn.vpn.ui.home.ConnectionControl
import org.fptn.vpn.ui.home.VpnSwitchDialog
import org.fptn.vpn.ui.theme.FptnTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class ControlsInstrumentedTest : ComposeUiTest() {
    private fun show(content: @Composable () -> Unit) {
        compose.runOnIdle {
            activity.setContent { FptnTheme { Column { content() } } }
        }
    }

    @Test
    fun eachRowHasOneActionAndDisabledOptionsKeepTheirGuard() {
        var calls = 0
        show {
            var checked by remember { mutableStateOf(false) }
            SettingsGroup {
                SwitchRow("Switch", checked, {
                    calls++
                    checked = it
                })
                CheckRow("Checkbox", checked) {
                    calls++
                    checked = it
                }
                RadioRow("Radio", true, { calls++ })
                SwitchRow("Locked", false, { calls++ }, enabled = false)
            }
        }
        compose
            .onNodeWithText("Switch")
            .assertIsOff()
            .performClick()
            .assertIsOn()
        compose
            .onNodeWithText("Checkbox")
            .assertIsOn()
            .performClick()
            .assertIsOff()
        compose.onNodeWithText("Radio").assertIsSelected().performClick()
        compose.onNodeWithText("Locked").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(3, calls) }
    }

    @Test
    fun sliderCommitsEverySelectedPosition() {
        val values = mutableListOf<Float>()
        show {
            var position by remember { mutableFloatStateOf(0f) }
            DiscreteSeekBar("Attempts", position.toString(), position) {
                values.add(it)
                position = it
            }
        }
        for (target in listOf(1f, 2f, 3f, 0f)) {
            compose.onNodeWithContentDescription("Attempts").performSemanticsAction(SemanticsActions.SetProgress) {
                it(target)
            }
            compose.runOnIdle { assertEquals(target, values.last()) }
        }
        assertEquals(listOf(1f, 2f, 3f, 0f), values)
    }

    @Test
    fun controlDispatchesTheOriginalCallbackInEachState() {
        var state by mutableStateOf(ConnectionState.DISCONNECTED)
        val clicks = mutableListOf<ConnectionState>()
        show { ConnectionControl(state, resumed = false) { clicks.add(state) } }
        for (next in ConnectionState.entries) {
            compose.runOnIdle { state = next }
            val action = if (next.isActiveState) R.string.disconnect_vpn else R.string.connect_vpn
            compose.onNodeWithContentDescription(activity.getString(action)).performClick()
        }
        compose.runOnIdle { assertEquals(ConnectionState.entries.toList(), clicks) }
    }

    @Test
    fun switchVpnRequiresExplicitConfirmation() {
        val events = mutableListOf<String>()
        show { VpnSwitchDialog({ events.add("confirm") }, { events.add("cancel") }) }
        compose.onNodeWithText(activity.getString(R.string.cancel_button)).performClick()
        compose.onNodeWithText(activity.getString(R.string.vpn_switch_button)).performClick()
        compose.runOnIdle { assertEquals(listOf("cancel", "confirm"), events) }
    }
}
