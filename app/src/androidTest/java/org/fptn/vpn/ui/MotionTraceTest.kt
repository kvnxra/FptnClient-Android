package org.fptn.vpn.ui

import android.content.Intent
import android.os.Trace
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.ConnectedServer
import org.fptn.vpn.ui.home.HomeDashboard
import org.fptn.vpn.ui.home.TrafficCard
import org.fptn.vpn.ui.navigation.AppNavHost
import org.fptn.vpn.ui.navigation.AppRoute
import org.fptn.vpn.ui.theme.FptnTheme
import org.junit.Assume.assumeTrue
import org.junit.Test

// Opt-in Perfetto workload. Use the real Android frame clock, outside ComposeTestRule.
class MotionTraceTest {
    @Test
    fun traceDashboardAndNavigation() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("traceMotion") == "true")
        val inst = InstrumentationRegistry.getInstrumentation()
        val activity =
            inst.startActivitySync(
                MainActivity
                    .intentForRoute(inst.targetContext, AppRoute.LOGIN)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            ) as MainActivity
        var state by mutableStateOf(ConnectionState.DISCONNECTED)
        var visible by mutableStateOf(true)
        var index by mutableStateOf(0)
        var navigate by mutableStateOf(false)
        lateinit var controller: NavHostController

        fun step(
            ms: Long,
            change: () -> Unit,
        ) {
            inst.runOnMainSync(change)
            Thread.sleep(ms)
        }

        fun section(
            name: String,
            block: () -> Unit,
        ) {
            Trace.beginSection("FPTN/$name")
            try {
                block()
            } finally {
                Trace.endSection()
            }
        }
        try {
            step(1500) {
                activity.setContent {
                    FptnTheme {
                        if (navigate) {
                            controller = rememberNavController()
                            AppNavHost(controller, AppRoute.HOME)
                        } else {
                            Column(Modifier.fillMaxSize()) {
                                Box(Modifier.weight(1f)) {
                                    val connected = state == ConnectionState.CONNECTED
                                    val label =
                                        when (state) {
                                            ConnectionState.CONNECTED -> R.string.connected
                                            ConnectionState.DISCONNECTED -> R.string.disconnected
                                            else -> R.string.connecting
                                        }
                                    HomeDashboard(
                                        state,
                                        visible,
                                        stringResource(label),
                                        if (connected) { { "00:00:12" } } else null,
                                        false,
                                        {},
                                    ) {
                                        ConnectedServer(listOf(ServerEntity.AUTO), "Auto")
                                        if (connected) {
                                            TrafficCard(
                                                rates[index],
                                                "1.01 Mbps",
                                                "12 GB",
                                                "12 MB",
                                                false,
                                                null,
                                            )
                                        }
                                    }
                                }
                                BottomNavBar(true, false, {}, {}, {})
                            }
                        }
                    }
                }
            }

            fun connect() {
                step(300) { state = ConnectionState.CONNECTING }
                step(600) { state = ConnectionState.CONNECTED }
                step(150) { state = ConnectionState.RECONNECTING }
                step(500) { state = ConnectionState.CONNECTED }
            }
            connect()
            repeat(5) {
                section("connect") {
                    step(550) { state = ConnectionState.DISCONNECTED }
                    connect()
                }
                section("traffic") { repeat(12) { step(150) { index = (index + 1) % rates.size } } }
                section("rotate") { Thread.sleep(2000) }
                step(450) { visible = false }
                section("hidden") { Thread.sleep(500) }
                step(500) {
                    visible = true
                    state = ConnectionState.DISCONNECTED
                }
                section("idle") { Thread.sleep(500) }
            }
            step(1800) { navigate = true }

            fun navigateOnce() {
                step(550) { controller.navigate(AppRoute.SETTINGS) }
                step(550) { controller.navigate(AppRoute.APPEARANCE) }
                step(550) { controller.popBackStack() }
                step(550) { controller.popBackStack() }
            }
            navigateOnce()
            repeat(5) { section("navigation") { navigateOnce() } }
        } finally {
            inst.runOnMainSync { activity.finish() }
        }
    }
}
