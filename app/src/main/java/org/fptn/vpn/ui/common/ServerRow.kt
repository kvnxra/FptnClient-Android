package org.fptn.vpn.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity

// ServerEntity appends a regional indicator pair. Keep the country information even
// on devices whose system font cannot render flags.
internal fun String.displayServerInfo(): String {
    val end = length
    if (end < 5 || this[end - 5] != ' ') return this
    val first = codePointAt(end - 4)
    val second = codePointAt(end - 2)
    val regional = 0x1F1E6..0x1F1FF
    if (first !in regional || second !in regional) return this
    return dropLast(4) + ('A' + (first - regional.first)) + ('A' + (second - regional.first))
}

@Composable
fun ServerRow(server: ServerEntity, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (server.IsAuto()) RowIcon(R.drawable.ic_logo)
        Column(Modifier.weight(1f)) {
            Text(server.serverInfo.displayServerInfo(), style = MaterialTheme.typography.titleMedium)
            if (!server.IsAuto() && server.pingMs != 0L) {
                val ping = server.pingMs
                val colors = MaterialTheme.colorScheme
                val color = when {
                    ping < 0 || ping >= 300 -> colors.error
                    ping < 150 -> colors.primary
                    ping < 200 -> colors.secondary
                    else -> colors.tertiary
                }
                Text(
                    text = if (ping > 0) stringResource(R.string.server_ping, ping) else stringResource(R.string.server_unreachable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                )
            }
        }
        if (!server.IsAuto() && server.isCensured) {
            Icon(
                painterResource(R.drawable.ic_logo),
                stringResource(R.string.server_censured),
                Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
