/*
 * FPTN Android Client
 * Copyright (C) 2026  Skokov Stanislav, Enin Sergey
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 * Website: https://fptn.org
 */

package org.fptn.vpn.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private const val BUFFER_SIZE = 300

@Composable
internal fun TrafficSpeedChart(sample: LongArray?) {
    val samples = remember { mutableStateListOf<LongArray>() }
    LaunchedEffect(sample) {
        if (sample != null) {
            if (samples.size == BUFFER_SIZE) samples.removeAt(0)
            samples.add(sample.copyOf())
        }
    }
    val colors = MaterialTheme.colorScheme
    val path = remember { Path() }
    val density = LocalDensity.current
    val upload =
        remember(density) {
            with(density) { PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) }
        }
    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
        for (i in 1..3) {
            val y = size.height * i / 4
            drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y))
        }
        if (samples.size < 2) return@Canvas
        // Same ceiling as the original chart, kept in bytes/s (0.001 Mbps = 125 B/s).
        val ceiling = samples.maxOf { maxOf(it[0], it[1]) }.coerceAtLeast(125L) * 1.25f
        val height = size.height - 6.dp.toPx()
        val step = size.width / samples.lastIndex
        for (series in 0..1) {
            path.rewind()
            samples.forEachIndexed { index, values ->
                val y = height * (1f - values[series] / ceiling)
                if (index == 0) path.moveTo(0f, y) else path.lineTo(step * index, y)
            }
            val color = if (series == 0) colors.primary else colors.tertiary
            drawPath(path, color, style = Stroke(width = 2.dp.toPx(), pathEffect = if (series == 0) null else upload))
            path.lineTo(size.width, size.height)
            path.lineTo(0f, size.height)
            path.close()
            drawPath(path, color.copy(alpha = 0.14f))
        }
    }
}
