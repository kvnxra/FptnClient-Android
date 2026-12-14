package org.fptn.vpn.ui.bypassmethod

import android.content.ComponentName
import android.content.ServiceConnection
import android.os.IBinder
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elvishew.xlog.XLog
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity
import org.fptn.vpn.enums.BypassCensorshipMethod
import org.fptn.vpn.enums.ConnectionStrategy
import org.fptn.vpn.enums.SniSpoofingMode
import org.fptn.vpn.exception.PVNClientException
import org.fptn.vpn.services.snichecker.SniCheckerService
import org.fptn.vpn.services.snichecker.SniCheckerServiceState
import org.fptn.vpn.services.tile.FptnTileService
import org.fptn.vpn.ui.common.ActionRow
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.ChoiceRow
import org.fptn.vpn.ui.common.RadioRow
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SupportingText
import org.fptn.vpn.ui.common.TonalCard
import org.fptn.vpn.ui.common.displayServerInfo

private const val TAG = "BypassMethodsScreen"

@Composable
fun BypassMethodsScreen(
    onNavigateHome: () -> Unit,
    onNavigateSettings: () -> Unit,
    viewModel: BypassMethodsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val bypassMethod by viewModel.bypassCensorshipMethodMutableLiveData.observeAsState(
        BypassCensorshipMethod.TLS_OBFUSCATION,
    )
    val connectionStrategy by viewModel.connectionStrategyMutableLiveData.observeAsState(ConnectionStrategy.DUAL_TUNNEL)
    val sniSpoofingMode by viewModel.sniSpoofingModeMutableLiveData.observeAsState(SniSpoofingMode.SNI)
    val currentSni by viewModel.sniMutableLiveData.observeAsState("")
    val sniCount by viewModel.sniCountLiveData.observeAsState(0)
    val serviceState by viewModel.serviceState.observeAsState(SniCheckerServiceState.INACTIVE)
    val currentCheckingSni by viewModel.currentCheckingSniInfo.observeAsState("")
    val currentProgress by viewModel.currentProgress.observeAsState(android.util.Pair(0, 1))
    val selectedCheckingServer by viewModel.selectedServer.observeAsState(ServerEntity.AUTO)
    val foundedSni by viewModel.foundedSniEvent.observeAsState()

    var showShareDialog by remember { mutableStateOf(false) }
    var autoSelectServers by remember { mutableStateOf<List<ServerEntity>?>(null) }
    var showEditSniDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            viewModel.loadDefaultSni()
        } catch (err: PVNClientException) {
            XLog.tag(TAG).w("Failed to load default SNI list: %s", err.errorMessage)
        }
    }

    LaunchedEffect(foundedSni) {
        foundedSni?.let { sni ->
            Toast.makeText(context, context.getString(R.string.found_sni, sni), Toast.LENGTH_LONG).show()
        }
    }

    // Bind/unbind SniCheckerService on start/stop, exactly like the legacy Activity's
    // onStart/onStop overrides.
    val currentViewModel = rememberUpdatedState(viewModel)
    DisposableEffect(lifecycleOwner) {
        var connection: ServiceConnection? = null
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        val conn =
                            object : ServiceConnection {
                                override fun onServiceConnected(
                                    name: ComponentName?,
                                    service: IBinder?,
                                ) {
                                    val binder = service as SniCheckerService.LocalBinder
                                    currentViewModel.value.subscribeService(binder.service)
                                }

                                override fun onServiceDisconnected(name: ComponentName?) {
                                    currentViewModel.value.unsubscribe()
                                }
                            }
                        connection = conn
                        SniCheckerService.bindService(context, conn)
                    }

                    Lifecycle.Event.ON_STOP -> {
                        connection?.let {
                            try {
                                context.unbindService(it)
                            } catch (e: Exception) {
                                XLog.tag(TAG).e("Error unbinding SNI checker service: %s", e.message)
                            }
                        }
                        connection = null
                    }

                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            connection?.let {
                try {
                    context.unbindService(it)
                } catch (e: Exception) {
                    XLog.tag(TAG).e("Error unbinding SNI checker service: %s", e.message)
                }
            }
        }
    }

    fun onAutoSelectClicked() {
        if (viewModel.serviceState.value == SniCheckerServiceState.INACTIVE) {
            if (FptnTileService.getServiceStateMutableLiveData().value?.isActiveState == true) {
                Toast.makeText(context, R.string.cannot_start_sni_check_vpn_active, Toast.LENGTH_SHORT).show()
                onNavigateHome()
                return
            }
            Futures.addCallback(
                viewModel.getAllServers(),
                object : FutureCallback<List<ServerEntity>> {
                    override fun onSuccess(result: List<ServerEntity>) {
                        autoSelectServers = result
                    }

                    override fun onFailure(t: Throwable) {
                        XLog.tag(TAG).e("Failed to load server list for SNI auto-select: %s", t.message)
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        } else {
            SniCheckerService.stopChecking(context)
        }
    }

    val showSniSection = bypassMethod == BypassCensorshipMethod.SNI_REALITY
    // While SNI auto-select is scanning, keep the user on this screen — navigating away would
    // lose sight of the running scan, and a fresh launch already reopens here too (see
    // SplashScreen's `sniActive` routing). Blocks both the bottom nav (below) and the system
    // back gesture — the NavHost's back stack can otherwise hold earlier screens reached via
    // the reverse-bridge, since those don't `popUpTo` the way Splash's routing does.
    val sniCheckingActive = serviceState == SniCheckerServiceState.ACTIVE
    BackHandler(enabled = sniCheckingActive) {}

    // While checking is active, scroll down to the stop button so the user lands on it
    // straight away instead of having to scroll past everything above the SNI section —
    // whether that's opening the screen fresh (Splash already routes here while active) or
    // just switching away and back while a scan keeps running.
    val scrollState = rememberScrollState()
    var autoScanCardOffsetPx by remember { mutableIntStateOf(0) }
    var scrolledToActiveScan by remember { mutableStateOf(false) }
    LaunchedEffect(sniCheckingActive, autoScanCardOffsetPx) {
        if (sniCheckingActive && autoScanCardOffsetPx > 0 && !scrolledToActiveScan) {
            scrolledToActiveScan = true
            scrollState.animateScrollTo(autoScanCardOffsetPx)
        } else if (!sniCheckingActive) {
            scrolledToActiveScan = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(16.dp),
        ) {
            ScreenTitle(stringResource(R.string.bypass_methods_title))
            SectionTitle(stringResource(R.string.connection_strategy_title))
            SettingsGroup(Modifier.selectableGroup()) {
                ConnectionStrategy.entries.forEach { strategy ->
                    RadioRow(
                        label = connectionStrategyLabel(strategy),
                        selected = connectionStrategy == strategy,
                        onSelect = {
                            XLog.tag(TAG).i("Connection strategy selected [strategy=%s]", strategy)
                            viewModel.setConnectionStrategy(strategy)
                        },
                        enabled = !sniCheckingActive,
                    )
                }
            }

            SectionTitle(stringResource(R.string.bypass_methods_title))
            SettingsGroup(Modifier.selectableGroup()) {
                RadioRow(
                    label = stringResource(R.string.tls_handshake_obfuscation_radio_button_label),
                    selected = bypassMethod == BypassCensorshipMethod.TLS_OBFUSCATION,
                    onSelect = {
                        XLog.tag(TAG).i("Bypass method selected [method=TLS_OBFUSCATION]")
                        viewModel.setBypassMethod(BypassCensorshipMethod.TLS_OBFUSCATION)
                    },
                    enabled = !sniCheckingActive,
                )
                RadioRow(
                    label = stringResource(R.string.sni_reality_radio_button_label),
                    selected = bypassMethod == BypassCensorshipMethod.SNI_REALITY,
                    onSelect = {
                        XLog.tag(TAG).i("Bypass method selected [method=SNI_REALITY]")
                        viewModel.setBypassMethod(BypassCensorshipMethod.SNI_REALITY)
                    },
                    enabled = !sniCheckingActive,
                )
            }
            if (showSniSection) {
                SettingsGroup(Modifier.padding(top = 24.dp)) {
                    ChoiceRow(
                        title = stringResource(R.string.sni_reality_radio_button_label),
                        items = SniSpoofingMode.entries,
                        selected = sniSpoofingMode,
                        label = { sniSpoofingModeLabel(it) },
                        onSelect = { viewModel.setSniSpoofingMode(it) },
                        enabled = !sniCheckingActive,
                    )
                    ActionRow(
                        title = stringResource(R.string.your_current_sni),
                        icon = R.drawable.ic_baseline_your_servers_24,
                        description = currentSni,
                        enabled = !sniCheckingActive,
                        onClick = { showEditSniDialog = true },
                    )
                }
                SupportingText(stringResource(R.string.sni_text_description), Modifier.padding(16.dp))
                TonalCard(
                    modifier =
                        Modifier.onGloballyPositioned { coordinates ->
                            autoScanCardOffsetPx = coordinates.positionInParent().y.toInt()
                        },
                ) {
                    Text(stringResource(R.string.auto_sni_label), style = MaterialTheme.typography.titleMedium)
                    SupportingText("${stringResource(R.string.loaded_sni_label)} $sniCount")
                    if (sniCheckingActive) {
                        SupportingText(stringResource(R.string.server_label))
                        Text(selectedCheckingServer.serverInfo.displayServerInfo())
                        SupportingText(stringResource(R.string.checking_current_sni))
                        Text(currentCheckingSni)
                        LinearProgressIndicator(
                            progress = {
                                if (currentProgress.second > 0) {
                                    currentProgress.first.toFloat() / currentProgress.second.toFloat()
                                } else {
                                    0f
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("${currentProgress.first}/${currentProgress.second}")
                    }
                    Button(
                        onClick = ::onAutoSelectClicked,
                        enabled = sniCount > 0 || sniCheckingActive,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            stringResource(
                                if (sniCheckingActive) {
                                    R.string.stop_sni_checking_button_label
                                } else {
                                    R.string.auto_select_sni
                                },
                            ),
                        )
                    }
                }
            }
        }

        BottomNavBar(
            isHomeScreen = false,
            isSettingsScreen = false,
            onNavigateHome = onNavigateHome,
            onNavigateSettings = onNavigateSettings,
            onShare = { showShareDialog = true },
            homeEnabled = !sniCheckingActive,
            settingsEnabled = !sniCheckingActive,
        )
    }

    autoSelectServers?.let { servers ->
        AutoSelectSniDialog(
            servers = servers,
            onCancel = { autoSelectServers = null },
            onStart = { server, resetChecked ->
                XLog.tag(TAG).i(
                    "Starting SNI auto-select [server=%s, resetChecked=%b]",
                    server.serverInfo,
                    resetChecked,
                )
                SniCheckerService.startChecking(context, server, resetChecked, bypassMethod)
                autoSelectServers = null
            },
        )
    }

    if (showEditSniDialog) {
        EditSniDialog(
            initialSni = viewModel.currentSni.orEmpty(),
            suggestions = remember { loadSniSuggestions(context) },
            onSave = {
                XLog.tag(TAG).i("SNI edit saved [sni=%s]", it)
                viewModel.validateAndSetSni(it)
            },
            onResetDefault = {
                XLog.tag(TAG).i("SNI reset to default")
                viewModel.resetToDefault()
            },
            onDismiss = { showEditSniDialog = false },
        )
    }

    if (showShareDialog) {
        ShareDialog(onDismiss = { showShareDialog = false })
    }
}

@Composable
private fun connectionStrategyLabel(strategy: ConnectionStrategy): String =
    when (strategy) {
        ConnectionStrategy.DUAL_TUNNEL -> stringResource(R.string.connection_strategy_dual)
        ConnectionStrategy.ROLLING_TUNNEL -> stringResource(R.string.connection_strategy_rolling)
        ConnectionStrategy.TRIPLE_TUNNEL -> stringResource(R.string.connection_strategy_triple)
    }

@Composable
private fun sniSpoofingModeLabel(mode: SniSpoofingMode): String =
    when (mode) {
        SniSpoofingMode.SNI -> stringResource(R.string.sni)
        SniSpoofingMode.SNI_REALITY_CHROME_149 -> stringResource(R.string.sni_reality_radio_button_label_chrome_149)
        SniSpoofingMode.SNI_REALITY_CHROME_148 -> stringResource(R.string.sni_reality_radio_button_label_chrome_148)
        SniSpoofingMode.SNI_REALITY_CHROME_147 -> stringResource(R.string.sni_reality_radio_button_label_chrome_147)
        SniSpoofingMode.SNI_REALITY_CHROME_146 -> stringResource(R.string.sni_reality_radio_button_label_chrome_146)
        SniSpoofingMode.SNI_REALITY_CHROME_145 -> stringResource(R.string.sni_reality_radio_button_label_chrome_145)
        SniSpoofingMode.SNI_REALITY_FIREFOX_151 -> stringResource(R.string.sni_reality_radio_button_label_firefox_151)
        SniSpoofingMode.SNI_REALITY_FIREFOX_150 -> stringResource(R.string.sni_reality_radio_button_label_firefox_150)
        SniSpoofingMode.SNI_REALITY_FIREFOX_149 -> stringResource(R.string.sni_reality_radio_button_label_firefox_149)
        SniSpoofingMode.SNI_REALITY_YANDEX_26_4 -> stringResource(R.string.sni_reality_radio_button_label_yandex_26_4)
        SniSpoofingMode.SNI_REALITY_YANDEX_26_3 -> stringResource(R.string.sni_reality_radio_button_label_yandex_26_3)
        SniSpoofingMode.SNI_REALITY_YANDEX_25 -> stringResource(R.string.sni_reality_radio_button_label_yandex_25)
        SniSpoofingMode.SNI_REALITY_YANDEX_24 -> stringResource(R.string.sni_reality_radio_button_label_yandex_24)
        SniSpoofingMode.SNI_REALITY_SAFARI_26_5 -> stringResource(R.string.sni_reality_radio_button_label_safari_26_5)
        SniSpoofingMode.SNI_REALITY_SAFARI_26_4 -> stringResource(R.string.sni_reality_radio_button_label_safari_26_4)
    }
