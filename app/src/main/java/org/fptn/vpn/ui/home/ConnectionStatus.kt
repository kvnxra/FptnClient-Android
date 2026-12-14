package org.fptn.vpn.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R
import org.fptn.vpn.ui.theme.LocalMotionScale

@Composable
internal fun ConnectionStatus(status: String, error: Boolean, resumed: Boolean) {
    val animate = resumed && LocalMotionScale.current > 0f
    val style = MaterialTheme.typography.headlineSmall
    val colors = MaterialTheme.colorScheme
    val target = when {
        error -> colors.error
        else -> colors.onSurface
    }
    val color = if (animate) animateColorAsState(target, tween(200), label = "status") else null
    val opacity = remember { Animatable(1f) }
    var displayed by remember { mutableStateOf(status) }
    LaunchedEffect(status, animate) {
        if (!animate) {
            displayed = status
            opacity.snapTo(1f)
        } else {
            if (displayed != status) {
                opacity.animateTo(0f, tween(90))
                displayed = status
            }
            if (opacity.value < 1f) opacity.animateTo(1f, tween(110))
        }
    }

    val measurer = rememberTextMeasurer()
    val labels = listOf(
        stringResource(R.string.disconnected), stringResource(R.string.connecting),
        stringResource(R.string.connected), stringResource(R.string.waiting_for_network),
        stringResource(R.string.kill_switch_blocked),
    )
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(top = 12.dp).clearAndSetSemantics {
            liveRegion = LiveRegionMode.Polite
            text = AnnotatedString(status)
        },
        contentAlignment = Alignment.Center,
    ) {
        // Reserve the localized labels, but let arbitrary service errors grow.
        val width = constraints.maxWidth
        val height = remember(measurer, style, labels, width) {
            labels.maxOf { measurer.measure(it, style, constraints = Constraints(maxWidth = width)).size.height }
        }
        BasicText(
            text = if (animate) displayed else status,
            style = style.copy(textAlign = TextAlign.Center),
            color = { color?.value ?: target },
            modifier = Modifier.heightIn(min = with(LocalDensity.current) { height.toDp() })
                .graphicsLayer { alpha = if (animate) opacity.value else 1f },
        )
    }
}
