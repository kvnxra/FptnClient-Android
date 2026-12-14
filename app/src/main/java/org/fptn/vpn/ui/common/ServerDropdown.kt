package org.fptn.vpn.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity

@Composable
fun ServerDropdown(
    servers: List<ServerEntity>,
    selected: ServerEntity,
    onSelect: (ServerEntity) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var open by remember(enabled) { mutableStateOf(false) }
    val title = stringResource(R.string.select_server)
    SettingsGroup(modifier) {
        SettingsRow(
            hasValue = true,
            modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClickLabel = title) { open = true },
            trailing = { if (enabled) RowIcon(R.drawable.fptn_ms_expand_more) },
        ) {
            ServerRow(selected, Modifier.fillMaxWidth())
        }
    }
    if (open) {
        AppDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                SettingsGroup(Modifier.selectableGroup()) {
                    servers.forEach { server ->
                        val checked = server.id == selected.id
                        SettingsRow(
                            modifier =
                                Modifier.selectable(checked, role = Role.RadioButton) {
                                    if (enabled) onSelect(server)
                                    open = false
                                },
                            selected = checked,
                            hasValue = !server.IsAuto() && server.pingMs != 0L,
                            trailing = { if (checked) RowIcon(R.drawable.fptn_ms_check) },
                        ) {
                            ServerRow(server, Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}
