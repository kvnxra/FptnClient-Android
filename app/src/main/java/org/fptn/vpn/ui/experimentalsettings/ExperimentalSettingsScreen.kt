package org.fptn.vpn.ui.experimentalsettings

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.elvishew.xlog.XLog
import org.fptn.vpn.Constants
import org.fptn.vpn.R
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.services.tile.FptnTileService
import org.fptn.vpn.services.vpn.FptnService
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.MultilineTextInputDialog
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.SettingsRow
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SupportingText
import org.fptn.vpn.ui.common.SwitchRow
import org.fptn.vpn.ui.common.TonalCard
import org.fptn.vpn.ui.common.findActivity
import org.fptn.vpn.utils.SharedPrefUtils
import org.fptn.vpn.utils.startIfResolvable

private const val TAG = "ExperimentalSettingsScreen"
private val ATTEMPTS_COUNT_VALUES = intArrayOf(5, 15, 35, Int.MAX_VALUE)
private val FALLBACK_THRESHOLD_VALUES = intArrayOf(3, 6, 10, 15)

@Composable
fun ExperimentalSettingsScreen(
    onNavigateHome: () -> Unit,
    onNavigateSettings: () -> Unit,
) {
    val context = LocalContext.current
    var showShareDialog by remember { mutableStateOf(false) }
    var showDomainBlacklistDialog by remember { mutableStateOf(false) }

    var killSwitchEnabled by remember { mutableStateOf(SharedPrefUtils.getKillSwitchEnabled(context)) }
    var customDnsEnabled by remember { mutableStateOf(SharedPrefUtils.getCustomDnsEnabled(context)) }
    var customDnsInput by remember { mutableStateOf(SharedPrefUtils.getCustomDnsIpv4(context)) }
    val customDnsValid = customDnsInput.isEmpty() || isValidDnsAddress(customDnsInput)
    var showSpeedInNotification by remember { mutableStateOf(SharedPrefUtils.getShowSpeedInNotification(context)) }
    var showTrafficInNotification by remember { mutableStateOf(SharedPrefUtils.getShowTrafficInNotification(context)) }
    var showTrafficChart by remember { mutableStateOf(SharedPrefUtils.getShowTrafficChart(context)) }
    var allowLandscape by remember { mutableStateOf(SharedPrefUtils.getAllowLandscape(context)) }
    var adBlockEnabled by remember { mutableStateOf(SharedPrefUtils.getAdBlockEnabled(context)) }
    var domainBlacklistEnabled by remember { mutableStateOf(SharedPrefUtils.getDomainBlacklistEnabled(context)) }
    var reconnectOnChangeNetworkType by remember {
        mutableStateOf(SharedPrefUtils.getReconnectOnChangeNetworkTypeEnabled(context))
    }
    var reconnectOnChangeIp by remember { mutableStateOf(SharedPrefUtils.getReconnectOnChangeIPEnabled(context)) }
    var attemptsCountProgress by remember { mutableFloatStateOf(initialAttemptsCountProgress(context)) }
    var delayBetweenProgress by remember {
        mutableFloatStateOf((SharedPrefUtils.getDelayBetweenReconnect(context) - 1).toFloat())
    }
    var resetServerAfterDisconnect by remember {
        mutableStateOf(
            SharedPrefUtils.getResetSelectedServerEnabled(context),
        )
    }
    var resetServerAfterDisconnectOnException by remember {
        mutableStateOf(SharedPrefUtils.getResetSelectedServerOnExceptionEnabled(context))
    }
    var connectFailedHelpEnabled by remember { mutableStateOf(SharedPrefUtils.getConnectFailedHelpEnabled(context)) }
    var autoFallbackEnabled by remember { mutableStateOf(SharedPrefUtils.getAutoFallbackEnabled(context)) }
    var fallbackThresholdProgress by remember { mutableFloatStateOf(initialFallbackThresholdProgress(context)) }
    var tileButtonEnabled by remember { mutableStateOf(true) }
    var tileButtonUsedUp by remember { mutableStateOf(false) }

    fun resetToDefault() {
        killSwitchEnabled = false
        customDnsEnabled = false
        customDnsInput = ""
        showSpeedInNotification = false
        showTrafficInNotification = false
        showTrafficChart = true
        adBlockEnabled = true
        domainBlacklistEnabled = true
        reconnectOnChangeNetworkType = true
        reconnectOnChangeIp = true
        attemptsCountProgress = 2f
        delayBetweenProgress = 0f
        resetServerAfterDisconnect = true
        resetServerAfterDisconnectOnException = false
        connectFailedHelpEnabled = true
        autoFallbackEnabled = true
        fallbackThresholdProgress = 3f

        SharedPrefUtils.saveKillSwitchEnabled(context, false)
        SharedPrefUtils.saveCustomDnsEnabled(context, false)
        SharedPrefUtils.saveCustomDnsIpv4(context, "")
        SharedPrefUtils.saveShowSpeedInNotification(context, false)
        SharedPrefUtils.saveShowTrafficInNotification(context, false)
        SharedPrefUtils.saveShowTrafficChart(context, true)
        SharedPrefUtils.saveAdBlockEnabled(context, true)
        SharedPrefUtils.saveDomainBlacklistEnabled(context, true)
        SharedPrefUtils.saveDomainBlacklistDomains(context, Constants.DOMAIN_BLACKLIST_DEFAULT)
        SharedPrefUtils.saveReconnectOnChangeNetworkTypeEnabled(context, true)
        SharedPrefUtils.saveReconnectOnChangeIPEnabled(context, true)
        SharedPrefUtils.saveReconnectAttemptsCount(context, ATTEMPTS_COUNT_VALUES[2])
        SharedPrefUtils.saveDelayBetweenReconnect(context, 1)
        SharedPrefUtils.saveResetSelectedServerEnabled(context, true)
        SharedPrefUtils.saveResetSelectedServerOnExceptionEnabled(context, false)
        SharedPrefUtils.saveConnectFailedHelpEnabled(context, true)
        SharedPrefUtils.saveAutoFallbackEnabled(context, true)
        SharedPrefUtils.saveAutoFallbackThreshold(context, FALLBACK_THRESHOLD_VALUES[3])

        XLog.tag(TAG).i("Experimental settings reset to default")
        Toast.makeText(context, R.string.reset_to_default_success, Toast.LENGTH_SHORT).show()
    }

    fun requestQuickSettingsTile() {
        val statusBarManager =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.getSystemService(StatusBarManager::class.java) ?: return
            } else {
                TODO("VERSION.SDK_INT < Q")
            }
        tileButtonEnabled = false
        try {
            val componentName = ComponentName(context, FptnTileService::class.java)
            val label = context.getString(R.string.app_name)
            val icon = Icon.createWithResource(context, R.drawable.ic_logo)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                statusBarManager.requestAddTileService(
                    componentName,
                    label,
                    icon,
                    context.mainExecutor,
                ) { resultCode ->
                    when (resultCode) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                            XLog.tag(TAG).i("Quick settings tile already present")
                            Toast.makeText(context, R.string.tile_already_added, Toast.LENGTH_SHORT).show()
                            tileButtonUsedUp = true
                        }
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                            XLog.tag(TAG).i("Quick settings tile added successfully")
                            Toast.makeText(context, R.string.tile_added_successfully, Toast.LENGTH_SHORT).show()
                            tileButtonUsedUp = true
                        }
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> {
                            XLog.tag(TAG).w("Quick settings tile request was declined")
                            tileButtonEnabled = true
                        }
                        else -> {
                            XLog
                                .tag(
                                    TAG,
                                ).w("Quick settings tile request returned unexpected result [code=%d]", resultCode)
                            tileButtonEnabled = true
                        }
                    }
                }
            }
        } catch (e: Exception) {
            XLog.tag(TAG).e("Failed to request quick settings tile addition: %s", e.message)
            Toast.makeText(context, R.string.tile_addition_failed, Toast.LENGTH_SHORT).show()
            tileButtonEnabled = true
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            ScreenTitle(stringResource(R.string.experimental_features_label))
            SectionTitle(stringResource(R.string.orientation_settings_title))
            SettingsGroup {
                SwitchRow(
                    text = stringResource(R.string.allow_landscape_label),
                    checked = allowLandscape,
                    onCheckedChange = {
                        allowLandscape = it
                        SharedPrefUtils.saveAllowLandscape(context, it)
                        context.findActivity()?.requestedOrientation =
                            if (it) {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                    },
                )
            }

            SectionTitle(stringResource(R.string.ad_block_title))
            SettingsGroup {
                SwitchRow(
                    description = stringResource(R.string.ad_block_description),
                    text = stringResource(R.string.ad_block_enable),
                    checked = adBlockEnabled,
                    onCheckedChange = {
                        adBlockEnabled = it
                        SharedPrefUtils.saveAdBlockEnabled(context, it)
                    },
                )
            }

            SectionTitle(stringResource(R.string.domain_blacklist_title))
            SettingsGroup {
                SwitchRow(
                    description = stringResource(R.string.domain_blacklist_description),
                    text = stringResource(R.string.domain_blacklist_enable),
                    linkText = stringResource(R.string.domain_blacklist_enable_link),
                    onLinkClick = { showDomainBlacklistDialog = true },
                    checked = domainBlacklistEnabled,
                    onCheckedChange = {
                        domainBlacklistEnabled = it
                        SharedPrefUtils.saveDomainBlacklistEnabled(context, it)
                    },
                )
            }

            SectionTitle(stringResource(R.string.custom_dns_title))
            SettingsGroup {
                SwitchRow(
                    description = stringResource(R.string.custom_dns_description),
                    text = stringResource(R.string.custom_dns_enable),
                    checked = customDnsEnabled,
                    onCheckedChange = {
                        customDnsEnabled = it
                        SharedPrefUtils.saveCustomDnsEnabled(context, it)
                    },
                )
                if (customDnsEnabled) {
                    OutlinedTextField(
                        shape = RoundedCornerShape(16.dp),
                        value = customDnsInput,
                        onValueChange = { value ->
                            val filtered = value.filter { it.isDigit() || it == '.' }
                            customDnsInput = filtered
                            if (isValidDnsAddress(filtered)) {
                                SharedPrefUtils.saveCustomDnsIpv4(context, filtered)
                            }
                        },
                        placeholder = { Text(stringResource(R.string.custom_dns_hint)) },
                        isError = customDnsInput.isNotEmpty() && !customDnsValid,
                        supportingText = {
                            if (customDnsInput.isNotEmpty() && !customDnsValid) {
                                Text(stringResource(R.string.custom_dns_invalid))
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }

            SectionTitle(stringResource(R.string.speed_notification_title))
            SettingsGroup {
                SwitchRow(
                    text = stringResource(R.string.speed_notification_enable),
                    checked = showSpeedInNotification,
                    onCheckedChange = {
                        showSpeedInNotification = it
                        SharedPrefUtils.saveShowSpeedInNotification(context, it)
                    },
                )
                SwitchRow(
                    text = stringResource(R.string.traffic_notification_enable),
                    checked = showTrafficInNotification,
                    onCheckedChange = {
                        showTrafficInNotification = it
                        SharedPrefUtils.saveShowTrafficInNotification(context, it)
                    },
                )
            }

            SectionTitle(stringResource(R.string.home_screen_settings_title))
            SettingsGroup {
                SwitchRow(
                    text = stringResource(R.string.show_traffic_chart_label),
                    checked = showTrafficChart,
                    onCheckedChange = {
                        showTrafficChart = it
                        SharedPrefUtils.saveShowTrafficChart(context, it)
                    },
                )
            }

            SectionTitle(stringResource(R.string.connect_failed_help_settings_title))
            SettingsGroup {
                SwitchRow(
                    description = stringResource(R.string.connect_failed_help_settings_description),
                    text = stringResource(R.string.connect_failed_help_enable),
                    checked = connectFailedHelpEnabled,
                    onCheckedChange = {
                        connectFailedHelpEnabled = it
                        SharedPrefUtils.saveConnectFailedHelpEnabled(context, it)
                    },
                )
            }

            SectionTitle(stringResource(R.string.auto_fallback_title))
            SettingsGroup {
                SwitchRow(
                    text = stringResource(R.string.auto_fallback_enable),
                    checked = autoFallbackEnabled,
                    onCheckedChange = {
                        autoFallbackEnabled = it
                        SharedPrefUtils.saveAutoFallbackEnabled(context, it)
                    },
                )
                if (autoFallbackEnabled) {
                    DiscreteSeekBar(
                        label = stringResource(R.string.auto_fallback_threshold_label),
                        valueText =
                            String.format(
                                stringResource(R.string.auto_fallback_threshold_value),
                                FALLBACK_THRESHOLD_VALUES[fallbackThresholdProgress.toInt()],
                            ),
                        progress = fallbackThresholdProgress,
                        onProgressChange = {
                            fallbackThresholdProgress = it
                            SharedPrefUtils.saveAutoFallbackThreshold(context, FALLBACK_THRESHOLD_VALUES[it.toInt()])
                        },
                    )
                }
            }

            SectionTitle(stringResource(R.string.reconnection_on_failure_attempts))
            SettingsGroup {
                val attemptsValue = ATTEMPTS_COUNT_VALUES[attemptsCountProgress.toInt()]
                DiscreteSeekBar(
                    label = stringResource(R.string.attempts_count),
                    valueText =
                        if (attemptsValue == Int.MAX_VALUE) {
                            "∞"
                        } else {
                            String.format(stringResource(R.string.reconnect_attempts_text), attemptsValue)
                        },
                    progress = attemptsCountProgress,
                    onProgressChange = {
                        attemptsCountProgress = it
                        val value = ATTEMPTS_COUNT_VALUES[it.toInt()]
                        SharedPrefUtils.saveReconnectAttemptsCount(context, value)
                    },
                )
                DiscreteSeekBar(
                    label = stringResource(R.string.delay_between_attempts),
                    valueText =
                        String.format(
                            stringResource(R.string.delay_between_attempts_seconds),
                            delayBetweenProgress.toInt() + 1,
                        ),
                    progress = delayBetweenProgress,
                    onProgressChange = {
                        delayBetweenProgress = it
                        SharedPrefUtils.saveDelayBetweenReconnect(context, it.toInt() + 1)
                    },
                )
            }

            SectionTitle(stringResource(R.string.reconnect_on_change))
            SettingsGroup {
                SwitchRow(
                    text = stringResource(R.string.reconnect_on_change_network_type),
                    checked = reconnectOnChangeNetworkType,
                    onCheckedChange = {
                        reconnectOnChangeNetworkType = it
                        SharedPrefUtils.saveReconnectOnChangeNetworkTypeEnabled(context, it)
                    },
                )
                SwitchRow(
                    text = stringResource(R.string.reconnect_on_change_ip_address),
                    checked = reconnectOnChangeIp,
                    onCheckedChange = {
                        reconnectOnChangeIp = it
                        SharedPrefUtils.saveReconnectOnChangeIPEnabled(context, it)
                    },
                )
            }

            SectionTitle(stringResource(R.string.kill_switch_title))
            SettingsGroup {
                SwitchRow(
                    description = stringResource(R.string.kill_switch_description),
                    text = stringResource(R.string.kill_switch_enable),
                    checked = killSwitchEnabled,
                    onCheckedChange = {
                        killSwitchEnabled = it
                        SharedPrefUtils.saveKillSwitchEnabled(context, it)
                        if (!it && FptnTileService.getServiceStateMutableLiveData().value == ConnectionState.BLOCKED) {
                            FptnService.startToDisconnect(context)
                        }
                    },
                )
                SettingsRow {
                    SupportingText(stringResource(R.string.kill_switch_system_hint))
                    TextButton(onClick = { context.startIfResolvable(Intent(Settings.ACTION_VPN_SETTINGS)) }) {
                        Text(stringResource(R.string.kill_switch_system_button))
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SectionTitle(stringResource(R.string.quick_settings_tile_title))
                TonalCard {
                    SupportingText(stringResource(R.string.quick_settings_tile_description))
                    FilledTonalButton(
                        onClick = ::requestQuickSettingsTile,
                        enabled = tileButtonEnabled && !tileButtonUsedUp,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.quick_settings_tile_button))
                    }
                }
            }

            SectionTitle(stringResource(R.string.settings_reset_server_title))
            SettingsGroup {
                SwitchRow(
                    text = stringResource(R.string.settings_reset_server_on_disconnect),
                    checked = resetServerAfterDisconnect,
                    onCheckedChange = {
                        resetServerAfterDisconnect = it
                        SharedPrefUtils.saveResetSelectedServerEnabled(context, it)
                    },
                )
                if (!resetServerAfterDisconnect) {
                    SwitchRow(
                        text = stringResource(R.string.settings_reset_server_on_exception),
                        checked = resetServerAfterDisconnectOnException,
                        onCheckedChange = {
                            resetServerAfterDisconnectOnException = it
                            SharedPrefUtils.saveResetSelectedServerOnExceptionEnabled(context, it)
                        },
                    )
                }
            }

            TextButton(
                onClick = ::resetToDefault,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                Text(stringResource(R.string.reset_to_default_button))
            }
        }

        BottomNavBar(
            isHomeScreen = false,
            isSettingsScreen = false,
            onNavigateHome = onNavigateHome,
            onNavigateSettings = onNavigateSettings,
            onShare = { showShareDialog = true },
        )
    }

    if (showDomainBlacklistDialog) {
        MultilineTextInputDialog(
            title = stringResource(R.string.domain_blacklist_title),
            hint = stringResource(R.string.domain_blacklist_hint),
            initialText = remember { SharedPrefUtils.getDomainBlacklistDomains(context) },
            onSave = { SharedPrefUtils.saveDomainBlacklistDomains(context, it) },
            onDismiss = { showDomainBlacklistDialog = false },
        )
    }

    if (showShareDialog) {
        ShareDialog(onDismiss = { showShareDialog = false })
    }
}

@Composable
internal fun DiscreteSeekBar(
    label: String,
    valueText: String,
    progress: Float,
    onProgressChange: (Float) -> Unit,
) {
    SettingsRow {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(valueText, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        Slider(
            value = progress,
            onValueChange = onProgressChange,
            valueRange = 0f..3f,
            steps = 2,
            modifier =
                Modifier.semantics {
                    contentDescription = label
                    stateDescription = valueText
                },
        )
    }
}

private fun initialAttemptsCountProgress(context: android.content.Context): Float {
    val saved = SharedPrefUtils.getReconnectAttemptsCount(context)
    for (i in ATTEMPTS_COUNT_VALUES.indices) {
        if (ATTEMPTS_COUNT_VALUES[i] >= saved) return i.toFloat()
    }
    return 2f
}

private fun initialFallbackThresholdProgress(context: android.content.Context): Float {
    val saved = SharedPrefUtils.getAutoFallbackThreshold(context)
    for (i in FALLBACK_THRESHOLD_VALUES.indices) {
        if (FALLBACK_THRESHOLD_VALUES[i] >= saved) return i.toFloat()
    }
    return 1f
}

private fun isValidDnsAddress(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return false
    val parts = trimmed.split(".")
    if (parts.size != 4) return false
    return parts.all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }
}
