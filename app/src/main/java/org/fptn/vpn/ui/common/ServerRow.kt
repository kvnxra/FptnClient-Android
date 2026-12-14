package org.fptn.vpn.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fptn.vpn.R
import org.fptn.vpn.database.entity.ServerEntity
import java.util.Locale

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
internal fun ConnectedServer(
    servers: List<ServerEntity>,
    info: String,
) {
    // Auto selection can connect to a different server. Only use an exact service match.
    val server = remember(servers, info) { servers.firstOrNull { it.serverInfo == info } }
    SettingsGroup {
        SettingsRow(hasValue = true) {
            ServerRow(server, Modifier.fillMaxWidth(), fallback = info.displayServerInfo())
        }
    }
}

@Composable
fun ServerRow(
    server: ServerEntity?,
    modifier: Modifier = Modifier,
    fallback: String = "",
) {
    val auto = server?.IsAuto() == true
    val code = if (auto) null else server?.countryCode
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            val flag = countryFlag(code)
            if (flag == null) {
                RowIcon(if (auto) R.drawable.ic_logo else R.drawable.fptn_ms_public)
            } else {
                Image(
                    painterResource(flag),
                    contentDescription = code?.trim()?.uppercase(Locale.ROOT),
                    modifier = Modifier.size(32.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                server?.name ?: fallback,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!auto && server != null && server.pingMs != 0L) ServerPing(server.pingMs)
        }
        if (!auto && server?.isCensured == true) {
            Icon(
                painterResource(R.drawable.fptn_ms_shield),
                stringResource(R.string.server_censured),
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ServerPing(ping: Long) {
    val colors = MaterialTheme.colorScheme
    val color =
        when {
            ping < 0 || ping >= 300 -> colors.error
            ping < 150 -> colors.primary
            ping < 200 -> colors.secondary
            else -> colors.tertiary
        }
    val text =
        if (ping > 0) {
            stringResource(R.string.server_ping, ping)
        } else {
            stringResource(R.string.server_unreachable)
        }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Spacer(Modifier.size(7.dp).background(color, CircleShape))
        Text(text, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp))
    }
}
