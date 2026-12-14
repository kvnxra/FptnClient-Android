package org.fptn.vpn.ui.perappvpn

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elvishew.xlog.XLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fptn.vpn.R
import org.fptn.vpn.enums.PerAppVpnMode
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.HtmlLinkText
import org.fptn.vpn.ui.common.MultilineTextInputDialog
import org.fptn.vpn.ui.common.RadioRow
import org.fptn.vpn.ui.common.RowIcon
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.SettingsGroup
import org.fptn.vpn.ui.common.SettingsRow
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SwitchRow
import org.fptn.vpn.ui.common.TonalCard
import org.fptn.vpn.utils.SharedPrefUtils

private const val TAG = "PerAppVpnModeScreen"

@Composable
fun PerAppVpnModeScreen(
    onNavigateHome: () -> Unit,
    onNavigateSettings: () -> Unit,
    viewModel: PerAppVpnModeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val mode by viewModel.perAppVpnModeMutableLiveData.observeAsState(PerAppVpnMode.OFF)
    val apps by viewModel.appListMutableLiveData.observeAsState(emptyList())
    var searchQuery by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(viewModel.showSystemApps) }
    var splitTunnelEnabled by remember { mutableStateOf(SharedPrefUtils.getSplitTunnelDomainsEnabled(context)) }
    var showSplitTunnelDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    // Bumped after mutating an AppInfo in place (it's a plain mutable Java object shared with
    // the ViewModel, not Compose state), to force the derived list below to recompute.
    var toggleVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps(context.packageManager)
    }

    val displayApps =
        remember(apps, mode, searchQuery, toggleVersion) {
            apps
                .filter { searchQuery.isEmpty() || it.label.contains(searchQuery, ignoreCase = true) }
                .sortedWith(
                    compareByDescending<AppInfo> { isActive(it, mode) }
                        .thenBy { it.label.lowercase() },
                )
        }

    fun onToggle(app: AppInfo) {
        when (mode) {
            PerAppVpnMode.ONLY_ALLOWED -> app.isAllowed = !app.isAllowed
            PerAppVpnMode.EXCEPT_DISALLOWED -> app.isDisallowed = !app.isDisallowed
            else -> Unit
        }
        toggleVersion++
        viewModel.saveSelectedApps()
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                ScreenTitle(stringResource(R.string.per_app_vpn_settings_title))
                TonalCard { HtmlLinkText(stringResource(R.string.settings_per_app_russian_notice)) }
                SectionTitle(stringResource(R.string.split_tunnel_title))
                SettingsGroup {
                    SwitchRow(
                        text = stringResource(R.string.split_tunnel_enable),
                        linkText = stringResource(R.string.split_tunnel_enable_link),
                        onLinkClick = { showSplitTunnelDialog = true },
                        checked = splitTunnelEnabled,
                        onCheckedChange = {
                            splitTunnelEnabled = it
                            SharedPrefUtils.saveSplitTunnelDomainsEnabled(context, it)
                        },
                    )
                }
            }
            item {
                SectionTitle(stringResource(R.string.per_app_vpn_mode_title))
                SettingsGroup(Modifier.selectableGroup()) {
                    RadioRow(
                        label = stringResource(R.string.only_allowed_apps_mode_radio_button_label),
                        info = stringResource(R.string.only_allowed_radio_button_label_additional_info),
                        selected = mode == PerAppVpnMode.ONLY_ALLOWED,
                        onSelect = {
                            XLog.tag(TAG).i("Per-app VPN mode changed [mode=ONLY_ALLOWED]")
                            viewModel.setPerAppVpnMode(PerAppVpnMode.ONLY_ALLOWED)
                        },
                    )
                    RadioRow(
                        label = stringResource(R.string.disallowed_apps_radio_button_label),
                        info = stringResource(R.string.disallowed_apps_radio_button_label_additional_info),
                        selected = mode == PerAppVpnMode.EXCEPT_DISALLOWED,
                        onSelect = {
                            XLog.tag(TAG).i("Per-app VPN mode changed [mode=EXCEPT_DISALLOWED]")
                            viewModel.setPerAppVpnMode(PerAppVpnMode.EXCEPT_DISALLOWED)
                        },
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { RowIcon(R.drawable.ic_search_24) },
                    label = { Text(stringResource(R.string.search_apps_hint)) },
                )
                SettingsGroup(Modifier.padding(bottom = 8.dp)) {
                    SwitchRow(
                        text = stringResource(R.string.show_system_apps_label),
                        checked = showSystemApps,
                        onCheckedChange = {
                            showSystemApps = it
                            viewModel.setShowSystemApps(it)
                        },
                    )
                }
            }
            if (apps.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                itemsIndexed(displayApps, key = { _, app -> app.packageName }) { index, app ->
                    val top = if (index == 0) 24.dp else 8.dp
                    val bottom = if (index == displayApps.lastIndex) 24.dp else 8.dp
                    Box(Modifier.clip(RoundedCornerShape(top, top, bottom, bottom))) {
                        AppRow(app, mode) { onToggle(app) }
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
        )
    }

    if (showSplitTunnelDialog) {
        MultilineTextInputDialog(
            title = stringResource(R.string.split_tunnel_title),
            hint = stringResource(R.string.domain_blacklist_hint),
            initialText = remember { SharedPrefUtils.getSplitTunnelDomains(context) },
            onSave = { SharedPrefUtils.saveSplitTunnelDomains(context, it) },
            onDismiss = { showSplitTunnelDialog = false },
        )
    }

    if (showShareDialog) {
        ShareDialog(onDismiss = { showShareDialog = false })
    }
}

private fun isActive(
    app: AppInfo,
    mode: PerAppVpnMode,
): Boolean =
    when {
        app.isForcedExcluded -> true
        mode == PerAppVpnMode.ONLY_ALLOWED -> app.isAllowed
        mode == PerAppVpnMode.EXCEPT_DISALLOWED -> app.isDisallowed
        else -> false
    }

@Composable
private fun AppRow(
    app: AppInfo,
    mode: PerAppVpnMode,
    onToggle: () -> Unit,
) {
    val forcedExcluded = app.isForcedExcluded
    val checked =
        when {
            forcedExcluded -> mode == PerAppVpnMode.EXCEPT_DISALLOWED
            mode == PerAppVpnMode.ONLY_ALLOWED -> app.isAllowed
            mode == PerAppVpnMode.EXCEPT_DISALLOWED -> app.isDisallowed
            else -> false
        }
    val icon by produceState<Bitmap?>(null, app.icon) {
        value = withContext(Dispatchers.Default) { app.icon?.toBitmapCompat() }
    }
    SettingsRow(
        modifier =
            Modifier.toggleable(
                value = checked,
                enabled = !forcedExcluded,
                role = Role.Switch,
                onValueChange = { onToggle() },
            ),
        leading = {
            icon?.let { Image(it.asImageBitmap(), null, Modifier.size(32.dp)) } ?: Spacer(Modifier.size(32.dp))
        },
        trailing = { Switch(checked = checked, onCheckedChange = null, enabled = !forcedExcluded) },
    ) { Text(app.label) }
}

private fun Drawable.toBitmapCompat(): Bitmap {
    if (this is BitmapDrawable && bitmap != null) return bitmap
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}
