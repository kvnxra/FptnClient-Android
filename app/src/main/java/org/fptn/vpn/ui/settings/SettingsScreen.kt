package org.fptn.vpn.ui.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elvishew.xlog.XLog
import org.fptn.vpn.R
import org.fptn.vpn.enums.AppLogLevel
import org.fptn.vpn.ui.common.ActionRow
import org.fptn.vpn.ui.common.AppDialog
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.ChoiceRow
import org.fptn.vpn.ui.common.HtmlLinkText
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.SettingsRow
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SupportingText
import org.fptn.vpn.ui.common.SwitchRow
import org.fptn.vpn.ui.theme.LocalAppearance
import org.fptn.vpn.utils.PermissionsUtils
import org.fptn.vpn.utils.SharedPrefUtils
import org.fptn.vpn.utils.XLogInitializer
import org.fptn.vpn.utils.startIfResolvable

private const val TAG = "SettingsScreen"

@Composable
fun SettingsScreen(
    onLoggedOut: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateUpdateToken: () -> Unit,
    onNavigateBypassMethods: () -> Unit,
    onNavigatePerAppVpnMode: () -> Unit,
    onNavigateExperimentalSettings: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateAppearance: () -> Unit,
    onNavigateBackup: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showShareDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showClearLogsConfirm by remember { mutableStateOf(false) }
    var sponsorsExpanded by remember { mutableStateOf(false) }
    var showBatteryOptimizationDialog by remember { mutableStateOf(false) }
    var showBackgroundDataDialog by remember { mutableStateOf(false) }

    var batteryOptimizationGranted by remember { mutableStateOf(PermissionsUtils.checkBatteryOptimizations(context)) }
    var backgroundDataGranted by remember {
        mutableStateOf(PermissionsUtils.checkBackgroundDataTransferRestrictions(context))
    }
    var logLevel by remember { mutableStateOf(SharedPrefUtils.getLogLevel(context)) }

    val appVersion =
        remember {
            try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
            } catch (e: PackageManager.NameNotFoundException) {
                XLog.tag(TAG).e("Failed to read app version: %s", e.message)
                ""
            }
        }

    // Re-check permission state whenever the user comes back from the system settings screen,
    // exactly like the legacy Activity's onResume override.
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    batteryOptimizationGranted = PermissionsUtils.checkBatteryOptimizations(context)
                    backgroundDataGranted = PermissionsUtils.checkBackgroundDataTransferRestrictions(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ScreenTitle(stringResource(R.string.menu_settings))
            SettingsGroup(Modifier.padding(top = 8.dp)) {
                ActionRow(
                    title = stringResource(R.string.appearance),
                    description = stringResource(LocalAppearance.current.value.theme.label),
                    icon = R.drawable.ic_palette,
                    onClick = onNavigateAppearance,
                )
            }

            SectionTitle(stringResource(R.string.account))
            SettingsGroup {
                ActionRow(
                    icon = R.drawable.ic_baseline_update_24,
                    title = stringResource(R.string.update_token_button),
                    onClick = onNavigateUpdateToken,
                )
                SettingsRow { HtmlLinkText(stringResource(R.string.settings_token_info_html)) }
            }

            SectionTitle(stringResource(R.string.connection_settings))
            SettingsGroup {
                ActionRow(
                    icon = R.drawable.ic_logo_24,
                    title = stringResource(R.string.bypass_methods_title),
                    description = stringResource(R.string.bypass_methods_info),
                    onClick = onNavigateBypassMethods,
                )
                ActionRow(
                    icon = R.drawable.ic_per_app_vpn_mode,
                    title = stringResource(R.string.per_app_vpn_settings_title),
                    description = stringResource(R.string.per_app_vpn_mode_info),
                    onClick = onNavigatePerAppVpnMode,
                )
                ActionRow(
                    icon = R.drawable.ic_experimental_features_24,
                    title = stringResource(R.string.experimental_features_label),
                    description = stringResource(R.string.experimental_features_info),
                    onClick = onNavigateExperimentalSettings,
                )
            }

            SectionTitle(stringResource(R.string.required_permissions))
            SettingsGroup {
                SwitchRow(
                    icon = R.drawable.eco_battery_24,
                    text = stringResource(R.string.battery_optimization_request_dialog_title),
                    checked = batteryOptimizationGranted,
                    onCheckedChange = { if (!batteryOptimizationGranted) showBatteryOptimizationDialog = true },
                )
                SwitchRow(
                    icon = R.drawable.cloud_back_up_24,
                    text = stringResource(R.string.background_data_request_dialog_title),
                    checked = backgroundDataGranted,
                    onCheckedChange = { if (!backgroundDataGranted) showBackgroundDataDialog = true },
                )
            }

            SectionTitle(stringResource(R.string.logs))
            SettingsGroup {
                ActionRow(
                    title = stringResource(R.string.logs),
                    description = stringResource(R.string.view_and_copy_application_logs),
                    onClick = onNavigateLogs,
                )
                ChoiceRow(
                    title = stringResource(R.string.log_level_title),
                    items = AppLogLevel.entries,
                    selected = logLevel,
                    label = { logLevelLabel(it) },
                    onSelect = {
                        logLevel = it
                        SharedPrefUtils.saveLogLevel(context, it)
                        XLogInitializer.init(context)
                        XLog.tag(TAG).i("Log level changed [level=%s]", it)
                    },
                )
                ActionRow(
                    title = stringResource(R.string.clear_logs_button),
                    onClick = { showClearLogsConfirm = true },
                    destructive = true,
                )
            }
            SettingsGroup(Modifier.padding(top = 24.dp)) {
                ActionRow(
                    icon = R.drawable.cloud_back_up_24,
                    title = stringResource(R.string.backups_title),
                    description = stringResource(R.string.backups_info),
                    onClick = onNavigateBackup,
                )
            }

            SectionTitle(stringResource(R.string.about_fptn))
            SettingsGroup {
                SettingsRow {
                    SupportingText(appVersion)
                    HtmlLinkText(stringResource(R.string.info_message_html), bold = true)
                }
                ActionRow(
                    icon = R.drawable.ic_sponsors_update_24,
                    title = stringResource(R.string.sponsors_text),
                    expanded = sponsorsExpanded,
                    onClick = { sponsorsExpanded = !sponsorsExpanded },
                )
                if (sponsorsExpanded) {
                    SettingsRow { HtmlLinkText(stringResource(R.string.sponsors_usernames)) }
                }
            }
            SettingsGroup(Modifier.padding(top = 24.dp)) {
                ActionRow(
                    icon = R.drawable.ic_baseline_logout_24,
                    title = stringResource(R.string.logout_button),
                    destructive = true,
                    onClick = { showLogoutConfirm = true },
                )
            }
        }

        BottomNavBar(
            isHomeScreen = false,
            isSettingsScreen = true,
            onNavigateHome = onNavigateHome,
            onNavigateSettings = {},
            onShare = { showShareDialog = true },
        )
    }

    if (showShareDialog) {
        ShareDialog(onDismiss = { showShareDialog = false })
    }

    if (showLogoutConfirm) {
        AppDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(stringResource(R.string.dialog_logout_title)) },
            text = { Text(stringResource(R.string.dialog_logout_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    viewModel.deleteAllServers()
                    onLoggedOut()
                }) { Text(stringResource(R.string.yes)) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text(stringResource(R.string.no)) }
            },
        )
    }

    if (showBatteryOptimizationDialog) {
        AppDialog(
            onDismissRequest = { showBatteryOptimizationDialog = false },
            title = { Text(stringResource(R.string.battery_optimization_request_dialog_title)) },
            text = { Text(stringResource(R.string.battery_optimization_request_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showBatteryOptimizationDialog = false
                    requestBatteryOptimizationExemption(context)
                }) { Text(stringResource(R.string.grant)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showBatteryOptimizationDialog = false
                    XLog.tag(TAG).w("Battery optimization exemption denied by user")
                }) { Text(stringResource(R.string.deny)) }
            },
        )
    }

    if (showBackgroundDataDialog) {
        AppDialog(
            onDismissRequest = { showBackgroundDataDialog = false },
            title = { Text(stringResource(R.string.background_data_request_dialog_title)) },
            text = { Text(stringResource(R.string.background_data_request_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showBackgroundDataDialog = false
                    requestBackgroundDataTransferPermission(context)
                }) { Text(stringResource(R.string.grant)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showBackgroundDataDialog = false
                    XLog.tag(TAG).w("Background data transfer permission denied by user")
                }) { Text(stringResource(R.string.deny)) }
            },
        )
    }

    if (showClearLogsConfirm) {
        AppDialog(
            onDismissRequest = { showClearLogsConfirm = false },
            title = { Text(stringResource(R.string.dialog_clear_logs_title)) },
            text = { Text(stringResource(R.string.dialog_clear_logs_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showClearLogsConfirm = false
                    XLogInitializer.clearLogs(context)
                    Toast.makeText(context, R.string.logs_cleared, Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.yes)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearLogsConfirm = false }) { Text(stringResource(R.string.no)) }
            },
        )
    }
}

@SuppressLint("BatteryLife")
private fun requestBatteryOptimizationExemption(context: android.content.Context) {
    // On MIUI the OS never reports the exemption back — record that we asked so the
    // toggle can settle to granted instead of always showing off.
    SharedPrefUtils.saveBatteryOptimizationRequested(context, true)
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
    intent.data = Uri.parse("package:" + context.packageName)
    context.startIfResolvable(intent)
}

private fun requestBackgroundDataTransferPermission(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS)
    intent.data = Uri.parse("package:" + context.packageName)
    context.startIfResolvable(intent)
}

@Composable
private fun logLevelLabel(level: AppLogLevel): String =
    when (level) {
        AppLogLevel.VERBOSE -> stringResource(R.string.log_level_verbose)
        AppLogLevel.DEBUG -> stringResource(R.string.log_level_debug)
        AppLogLevel.INFO -> stringResource(R.string.log_level_info)
        AppLogLevel.WARN -> stringResource(R.string.log_level_warn)
        AppLogLevel.ERROR -> stringResource(R.string.log_level_error)
        AppLogLevel.NONE -> stringResource(R.string.log_level_none)
    }
