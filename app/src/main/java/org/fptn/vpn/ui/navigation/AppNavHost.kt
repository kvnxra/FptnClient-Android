package org.fptn.vpn.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import org.fptn.vpn.ui.theme.LocalMotionScale
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.services.snichecker.SniCheckerService
import org.fptn.vpn.services.snichecker.SniCheckerServiceState
import org.fptn.vpn.services.tile.FptnTileService
import org.fptn.vpn.ui.backup.BackupSettingsScreen
import org.fptn.vpn.ui.bypassmethod.BypassMethodsScreen
import org.fptn.vpn.ui.experimentalsettings.ExperimentalSettingsScreen
import org.fptn.vpn.ui.home.HomeScreen
import org.fptn.vpn.ui.login.LoginScreen
import org.fptn.vpn.ui.logs.LogsScreen
import org.fptn.vpn.ui.perappvpn.PerAppVpnModeScreen
import org.fptn.vpn.ui.settings.AppearanceScreen
import org.fptn.vpn.ui.settings.SettingsScreen
import org.fptn.vpn.ui.splash.SplashRoute
import org.fptn.vpn.ui.splash.SplashScreen
import org.fptn.vpn.ui.updatetoken.UpdateTokenScreen

/**
 * Route constants for the single-activity Compose navigation graph.
 *
 * Every screen in the app is a Compose destination here, so screen-to-screen navigation goes
 * straight through `navController.navigate` — there's no other activity in this app to bridge
 * to. `MainActivity.intentForRoute` still exists solely for launch points that don't have a
 * `NavController` to call, e.g. `SniCheckerService`'s notification tap `PendingIntent`.
 */
object AppRoute {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val UPDATE_TOKEN = "update_token"
    const val LOGS = "logs"
    const val PER_APP_VPN_MODE = "per_app_vpn_mode"
    const val BACKUP = "backup"
    const val BYPASS_METHODS = "bypass_methods"
    const val EXPERIMENTAL_SETTINGS = "experimental_settings"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"
    const val HOME = "home"
}

// NavHost can retain both destinations for a frame even for a snap. Give
// each page its own background and clip translated content to the viewport.
private fun NavGraphBuilder.page(route: String, content: @Composable () -> Unit) {
    composable(route) {
        Box(Modifier.fillMaxSize().clipToBounds().background(MaterialTheme.colorScheme.background)) {
            content()
        }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.rootChange(): Boolean {
    fun String?.root() = this == AppRoute.HOME || this == AppRoute.SETTINGS
    return initialState.destination.route.root() && targetState.destination.route.root()
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enterPage(distance: Int): EnterTransition =
    when {
        initialState.destination.route == AppRoute.SPLASH -> EnterTransition.None
        rootChange() -> fadeIn(tween(110, delayMillis = 70))
        else -> fadeIn(tween(160, delayMillis = 100)) + slideInHorizontally(tween(260)) { distance }
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.leavePage(): ExitTransition =
    when {
        initialState.destination.route == AppRoute.SPLASH -> ExitTransition.None
        rootChange() -> fadeOut(tween(70))
        else -> fadeOut(tween(100))
    }

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    startRoute: String = AppRoute.SPLASH,
) {
    // The VPN and the SNI search are mutually exclusive background jobs (enforced in
    // FptnService/SniCheckerService's static start methods) — whichever one is actually
    // running owns the screen, no matter how it was started (in-app button, Quick Settings
    // tile, or a notification tap). These observers key on the static LiveData both services
    // already expose, so a state flip anywhere jumps the user to the matching screen even if
    // they're currently elsewhere in the app.
    val vpnState by FptnTileService.getServiceStateMutableLiveData().observeAsState(ConnectionState.DISCONNECTED)
    val sniState by SniCheckerService.getStaticServiceStateLiveData().observeAsState(SniCheckerServiceState.INACTIVE)

    LaunchedEffect(vpnState.isActiveState) {
        if (vpnState.isActiveState) {
            navController.navigate(AppRoute.HOME) { launchSingleTop = true }
        }
    }
    LaunchedEffect(sniState == SniCheckerServiceState.ACTIVE) {
        if (sniState == SniCheckerServiceState.ACTIVE) {
            navController.navigate(AppRoute.BYPASS_METHODS) { launchSingleTop = true }
        }
    }

    val animate = LocalMotionScale.current > 0f
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val distance = with(LocalDensity.current) { 16.dp.roundToPx() } * direction
    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = Modifier.clipToBounds(),
        enterTransition = { if (animate) enterPage(distance) else EnterTransition.None },
        popEnterTransition = { if (animate) enterPage(-distance) else EnterTransition.None },
        exitTransition = { if (animate) leavePage() else ExitTransition.None },
    ) {
        page(AppRoute.SPLASH) {
            SplashScreen(
                onRouteResolved = { route ->
                    when (route) {
                        SplashRoute.Login ->
                            navController.navigate(AppRoute.LOGIN) {
                                popUpTo(AppRoute.SPLASH) { inclusive = true }
                            }
                        SplashRoute.BypassMethods ->
                            navController.navigate(AppRoute.BYPASS_METHODS) {
                                popUpTo(AppRoute.SPLASH) { inclusive = true }
                            }
                        SplashRoute.Home ->
                            navController.navigate(AppRoute.HOME) {
                                popUpTo(AppRoute.SPLASH) { inclusive = true }
                            }
                    }
                },
            )
        }
        page(AppRoute.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(AppRoute.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
        page(AppRoute.HOME) {
            HomeScreen(
                onNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true }
                },
                onNavigateUpdateToken = {
                    navController.navigate(AppRoute.UPDATE_TOKEN) { launchSingleTop = true }
                },
                onNavigateBypassMethods = {
                    navController.navigate(AppRoute.BYPASS_METHODS) { launchSingleTop = true }
                },
            )
        }
        page(AppRoute.UPDATE_TOKEN) {
            // Reachable from Settings/HomeScreen's nav rows.
            UpdateTokenScreen(
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onDoneNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) {
                        launchSingleTop = true
                        popUpTo(AppRoute.UPDATE_TOKEN) { inclusive = true }
                    }
                },
            )
        }
        page(AppRoute.LOGS) {
            // Only reachable today from SettingsScreen's nav row.
            LogsScreen(
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        page(AppRoute.PER_APP_VPN_MODE) {
            // Only reachable today from SettingsScreen's nav row.
            PerAppVpnModeScreen(
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        page(AppRoute.BACKUP) {
            // Only reachable today from SettingsScreen's nav row.
            BackupSettingsScreen(
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        page(AppRoute.BYPASS_METHODS) {
            // Reachable from Splash (first-run routing), Settings/HomeScreen's nav rows, and
            // SniCheckerService's notification tap intent.
            BypassMethodsScreen(
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        page(AppRoute.EXPERIMENTAL_SETTINGS) {
            // Only reachable today from SettingsScreen's nav row.
            ExperimentalSettingsScreen(
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onNavigateSettings = {
                    navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        page(AppRoute.APPEARANCE) {
            AppearanceScreen(
                onNavigateHome = { navController.navigate(AppRoute.HOME) { launchSingleTop = true } },
                onNavigateSettings = { navController.navigate(AppRoute.SETTINGS) { launchSingleTop = true } },
            )
        }
        page(AppRoute.SETTINGS) {
            // Reachable from every sub-screen's BottomNavBar, including HomeScreen's.
            SettingsScreen(
                onNavigateAppearance = {
                    if (!vpnState.isActiveState && sniState != SniCheckerServiceState.ACTIVE) {
                        navController.navigate(AppRoute.APPEARANCE) { launchSingleTop = true }
                    }
                },
                onLoggedOut = {
                    navController.navigate(AppRoute.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateHome = {
                    navController.navigate(AppRoute.HOME) { launchSingleTop = true }
                },
                onNavigateUpdateToken = {
                    navController.navigate(AppRoute.UPDATE_TOKEN) { launchSingleTop = true }
                },
                onNavigateBypassMethods = {
                    navController.navigate(AppRoute.BYPASS_METHODS) { launchSingleTop = true }
                },
                onNavigatePerAppVpnMode = {
                    navController.navigate(AppRoute.PER_APP_VPN_MODE) { launchSingleTop = true }
                },
                onNavigateExperimentalSettings = {
                    navController.navigate(AppRoute.EXPERIMENTAL_SETTINGS) { launchSingleTop = true }
                },
                onNavigateLogs = {
                    navController.navigate(AppRoute.LOGS) { launchSingleTop = true }
                },
                onNavigateBackup = {
                    navController.navigate(AppRoute.BACKUP) { launchSingleTop = true }
                },
            )
        }
    }
}
