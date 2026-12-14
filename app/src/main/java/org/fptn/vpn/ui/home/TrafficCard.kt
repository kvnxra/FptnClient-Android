package org.fptn.vpn.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
                R.drawable.fptn_ms_download,
                stringResource(R.string.traffic_download),
                downloadSpeed,
                downloadTraffic,
                MaterialTheme.colorScheme.primary,
                Modifier.weight(1f),
            )
            TrafficMetric(
                R.drawable.fptn_ms_upload,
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
        BasicText(
            rate,
            style = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 28.sp, stepSize = 2.sp),
        )
        SupportingText(total)
    }
}
