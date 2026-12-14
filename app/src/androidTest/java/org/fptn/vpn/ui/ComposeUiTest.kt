package org.fptn.vpn.ui

import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.fptn.vpn.ui.navigation.AppRoute
import org.junit.After
import org.junit.Before
import org.junit.Rule

// AndroidX Monitor lives in the app APK. Launch the host in that process directly,
// avoiding ActivityScenario's helper activity in the separate test APK.
abstract class ComposeUiTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    protected lateinit var activity: MainActivity

    @Before
    fun launchHost() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent =
            MainActivity
                .intentForRoute(instrumentation.targetContext, AppRoute.LOGIN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity = instrumentation.startActivitySync(intent) as MainActivity
    }

    @After
    fun finishHost() {
        if (::activity.isInitialized) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.runOnMainSync { activity.finish() }
            instrumentation.waitForIdleSync()
        }
    }
}
