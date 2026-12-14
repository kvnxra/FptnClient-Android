package org.fptn.vpn.ui

import android.util.Log
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.ConnectedServer
import org.fptn.vpn.ui.common.ServerDropdown
import org.fptn.vpn.ui.home.HomeDashboard
import org.fptn.vpn.ui.home.TrafficCard
import org.fptn.vpn.ui.theme.FptnTheme
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

internal val rates = listOf("0.00 Kbps", "1.01 Mbps", "371.70 Kbps", "488.65 Kbps", "12.50 Mbps", "0.00 Kbps")

class DashboardBoundsTest : ComposeUiTest() {
    @Test
    fun samplesDoNotMoveDashboard() {
        var index by mutableStateOf(-1)
        var chart by mutableStateOf(false)
        val server =
            ServerEntity
                .builder()
                .id(1)
                .name("DE-1")
                .countryCode("de")
                .pingMs(48)
                .build()
        val servers = listOf(ServerEntity.AUTO, server)
        val samples = rates + rates.map { it.replace('.', ',') }
        compose.runOnIdle {
            activity.setContent {
                FptnTheme {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            val connected = index >= 0
                            HomeDashboard(
                                if (connected) ConnectionState.CONNECTED else ConnectionState.CONNECTING,
                                false,
                                stringResource(if (connected) R.string.connected else R.string.connecting),
                                if (connected) { { "00:00:12" } } else null,
                                false,
                                {},
                            ) {
                                Box(Modifier.testTag("server")) {
                                    if (connected) {
                                        ConnectedServer(servers, server.serverInfo)
                                    } else {
                                        ServerDropdown(servers, ServerEntity.AUTO, {}, enabled = false)
                                    }
                                }
                                if (connected) {
                                    TrafficCard(
                                        samples[index],
                                        samples[samples.lastIndex - index],
                                        if (index % 2 == 0) "0 B" else "123456789.99 GB",
                                        "1234,56 MB",
                                        chart,
                                        longArrayOf(index.toLong(), 42),
                                        Modifier.testTag("traffic"),
                                    )
                                }
                            }
                        }
                        BottomNavBar(true, false, {}, {}, {}, Modifier.testTag("bar"))
                    }
                }
            }
        }

        fun bounds() =
            listOf(
                compose.onNodeWithContentDescription(activity.getString(R.string.disconnect_vpn)),
                compose.onNodeWithTag("server"),
                compose.onNodeWithTag("bar"),
            ).map { it.getUnclippedBoundsInRoot() }

        val pending = bounds()
        var worst = 0f
        for (show in listOf(false, true)) {
            compose.runOnIdle {
                chart = show
                index = 0
            }
            val initial = bounds()
            Log.i("DashboardBounds", "chart=$show pending=$pending connected=$initial")
            for (i in samples.indices) {
                compose.runOnIdle { index = i }
                val current = bounds()
                val delta =
                    current.zip(initial).maxOf { (a, b) ->
                        maxOf(
                            abs((a.left - b.left).value),
                            abs((a.right - b.right).value),
                            abs((a.top - b.top).value),
                            abs((a.bottom - b.bottom).value),
                        )
                    }
                worst = maxOf(delta, worst)
            }
            Log.i("DashboardBounds", "chart=$show worst=$worst dp")
        }
        assertTrue("sample delta = $worst dp", worst <= 1f)
        for ((a, b) in bounds().zip(pending)) {
            assertTrue("$a vs $b", abs((a.top - b.top).value) <= 1.dp.value)
        }
    }
}
