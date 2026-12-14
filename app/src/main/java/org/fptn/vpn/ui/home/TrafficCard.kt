package org.fptn.vpn.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.TonalCard

@Composable
fun TrafficCard(
    downloadSpeed: String,
    uploadSpeed: String,
    downloadTraffic: String,
    uploadTraffic: String,
    showChart: Boolean,
    speedSample: LongArray?,
    modifier: Modifier = Modifier,
) {
    TonalCard(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 252.dp || LocalDensity.current.fontScale >= 1.5f ||
                maxWidth < 220.dp * LocalDensity.current.fontScale
            val metrics: @Composable (Modifier) -> Unit = { slot ->
                TrafficMetric(
                    R.drawable.fptn_ms_download, stringResource(R.string.traffic_download),
                    downloadSpeed, downloadTraffic, MaterialTheme.colorScheme.primary, slot,
                )
                TrafficMetric(
                    R.drawable.fptn_ms_upload, stringResource(R.string.traffic_upload),
                    uploadSpeed, uploadTraffic, MaterialTheme.colorScheme.tertiary, slot,
                )
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { metrics(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { metrics(Modifier.weight(1f)) }
            }
        }
        if (showChart) TrafficSpeedChart(speedSample)
    }
}

@Composable
private fun TrafficMetric(
    @DrawableRes icon: Int,
    label: String,
    rate: String,
    total: String,
    color: Color,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(icon), null, Modifier.size(20.dp), tint = color)
            Text(label, color = color, style = MaterialTheme.typography.labelLarge)
        }
        // DataRateCalculator uses a literal final space. Keep the localized digits
        // intact and expose the original value as one accessibility announcement.
        val (number, unit) = splitSpeed(rate)
        Column(Modifier.clearAndSetSemantics { text = AnnotatedString(rate) }) {
            Text(number, style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 34.sp))
            Text(unit, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp))
        }
        Text(total, color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"))
    }
}

internal fun splitSpeed(rate: String): Pair<String, String> {
    val split = rate.lastIndexOf(' ')
    return if (split in 1 until rate.lastIndex) {
        rate.substring(0, split) to rate.substring(split + 1)
    } else {
        rate to ""
    }
}
