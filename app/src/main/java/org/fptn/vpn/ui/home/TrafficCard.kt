package org.fptn.vpn.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.SupportingText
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TrafficMetric(
                stringResource(R.string.traffic_download),
                downloadSpeed,
                downloadTraffic,
                MaterialTheme.colorScheme.primary,
                Modifier.weight(1f),
            )
            TrafficMetric(
                stringResource(R.string.traffic_upload),
                uploadSpeed,
                uploadTraffic,
                MaterialTheme.colorScheme.tertiary,
                Modifier.weight(1f),
            )
        }
        if (showChart) TrafficSpeedChart(speedSample)
    }
}

@Composable
private fun TrafficMetric(
    label: String,
    rate: String,
    total: String,
    color: Color,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = color, style = MaterialTheme.typography.labelLarge)
        Text(rate, style = MaterialTheme.typography.titleMedium)
        SupportingText(total)
    }
}
