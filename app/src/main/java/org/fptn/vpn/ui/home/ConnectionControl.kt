package org.fptn.vpn.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import org.fptn.vpn.R
import org.fptn.vpn.enums.ConnectionState
import org.fptn.vpn.ui.theme.LocalAppearance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class Silhouette(
    val periodMillis: Int = 0,
) {
    Square,
    Pending(3_000),
    Connected(24_000),
    Waiting,
    Blocked,
}

internal fun ConnectionState.silhouette(): Silhouette =
    when (this) {
        ConnectionState.DISCONNECTED -> Silhouette.Square
        ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> Silhouette.Pending
        ConnectionState.CONNECTED -> Silhouette.Connected
        ConnectionState.WAITING_FOR_NETWORK -> Silhouette.Waiting
        ConnectionState.BLOCKED -> Silhouette.Blocked
    }

// Sample matching rays once. Each outline has the same winding and starting point,
// including the superellipse, so intermediate points never cross during a morph.
private const val POINTS = 96
private val outlines =
    Silhouette.entries.associateWith { shape ->
        FloatArray(POINTS * 2) { i ->
            val angle = (i / 2) * 2 * PI / POINTS
            val x = cos(angle)
            val y = sin(angle)
            val radius =
                when (shape) {
                    Silhouette.Square -> 0.94 / sqrt(hypot(x * x, y * y))
                    Silhouette.Pending -> 0.91 + 0.085 * cos(6 * angle)
                    Silhouette.Connected -> 0.92 + 0.08 * cos(8 * angle)
                    Silhouette.Waiting -> 1.0
                    Silhouette.Blocked -> 0.88 + 0.12 * cos(8 * angle)
                }
            (radius * if (i % 2 == 0) x else y).toFloat()
        }
    }

private class Outline(
    initial: Silhouette,
) {
    private val points = outlines.getValue(initial).copyOf()
    private val path = Path()
    private var revision by mutableIntStateOf(0)
    private var drawnRevision = -1
    private var drawnRadius = 0f

    suspend fun moveTo(
        shape: Silhouette,
        animate: Boolean,
    ) {
        val target = outlines.getValue(shape)
        if (target.contentEquals(points)) return
        if (!animate) {
            target.copyInto(points)
            revision++
            return
        }
        val start = points.copyOf()
        Animatable(0f).animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 160f, visibilityThreshold = 0.001f)) {
            for (i in points.indices) points[i] = start[i] + (target[i] - start[i]) * value
            revision++
        }
    }

    fun path(radius: Float): Path {
        // Observe changes during drawing only, keeping layout and icon out of the frame loop.
        if (drawnRevision == revision && drawnRadius == radius) return path
        drawnRevision = revision
        drawnRadius = radius

        fun coord(i: Int) = radius * (1f + points[i % points.size])
        path.rewind()
        path.moveTo((coord(0) + coord(2)) / 2, (coord(1) + coord(3)) / 2)
        for (i in 2..points.size step 2) {
            path.quadraticTo(coord(i), coord(i + 1), (coord(i) + coord(i + 2)) / 2, (coord(i + 1) + coord(i + 3)) / 2)
        }
        path.close()
        return path
    }
}

@Composable
internal fun ConnectionControl(
    state: ConnectionState,
    resumed: Boolean,
    onClick: () -> Unit,
) {
    val shape = state.silhouette()
    val outline = remember { Outline(shape) }
    val angle = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    var systemMotion by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val duration = coroutineContext[MotionDurationScale]
        snapshotFlow { (duration?.scaleFactor ?: 1f) > 0f }.collect { systemMotion = it }
    }
    val animate = resumed && LocalAppearance.current.value.expressiveMotion && systemMotion
    LaunchedEffect(shape, animate) { outline.moveTo(shape, animate) }
    LaunchedEffect(animate, pressed) {
        if (animate) scale.animateTo(if (pressed) 0.96f else 1f, tween(120)) else scale.snapTo(1f)
    }
    LaunchedEffect(shape.periodMillis, animate) {
        if (!animate) {
            angle.snapTo(0f)
        } else if (shape.periodMillis == 0) {
            if (angle.value != 0f) {
                val nearest = kotlin.math.round(angle.value / 360f) * 360f
                angle.animateTo(nearest, spring(dampingRatio = 0.8f, stiffness = 400f))
                angle.snapTo(0f)
            }
        } else {
            val duration = coroutineContext[MotionDurationScale]
            while (isActive && duration?.scaleFactor != 0f) {
                angle.animateTo(angle.value + 360f, tween(shape.periodMillis, easing = LinearEasing))
                angle.snapTo(angle.value % 360f)
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    val (fill, foreground) =
        when (shape) {
            Silhouette.Square -> colors.primaryContainer to colors.onPrimaryContainer
            Silhouette.Blocked -> colors.error to colors.onError
            Silhouette.Waiting -> colors.secondaryContainer to colors.onSecondaryContainer
            Silhouette.Pending -> colors.tertiaryContainer to colors.onTertiaryContainer
            Silhouette.Connected -> colors.primary to colors.onPrimary
        }
    val action = if (state.isActiveState) R.string.disconnect_vpn else R.string.connect_vpn
    Box(
        Modifier
            .size(168.dp)
            .then(if (focused) Modifier.border(2.dp, colors.primary, RoundedCornerShape(40.dp)) else Modifier)
            .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.matchParentSize().graphicsLayer {
                rotationZ = angle.value
                scaleX = scale.value
                scaleY = scale.value
            },
        ) {
            drawPath(outline.path(size.minDimension / 2f), color = fill)
        }
        Icon(
            painterResource(R.drawable.fptn_ms_power_settings_new),
            stringResource(action),
            Modifier.size(72.dp),
            tint = foreground,
        )
    }
}
