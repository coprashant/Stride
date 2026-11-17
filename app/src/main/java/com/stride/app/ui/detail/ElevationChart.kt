package com.stride.app.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.stride.app.domain.model.ElevationSample
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.elevationUnitLabel
import kotlin.math.max

@Composable
fun ElevationChart(samples: List<ElevationSample>, modifier: Modifier = Modifier) {
    if (samples.size < 2) return

    val units = LocalUnitSystem.current
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = lineColor.copy(alpha = 0.18f)

    val minAltitude = samples.minOf { it.altitudeMeters }
    val maxAltitude = samples.maxOf { it.altitudeMeters }
    // A small minimum range keeps a flat route from looking noisy
    val range = max(maxAltitude - minAltitude, 10.0)
    val maxDistance = max(samples.last().distanceMeters, 1.0)
    val unit = elevationUnitLabel()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = Formatters.elevationValue(minAltitude, units) + " " + unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Formatters.elevationValue(maxAltitude, units) + " " + unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val width = size.width
            val height = size.height

            fun xFor(sample: ElevationSample): Float = (sample.distanceMeters / maxDistance * width).toFloat()
            fun yFor(sample: ElevationSample): Float =
                (height - (sample.altitudeMeters - minAltitude) / range * height).toFloat()

            val line = Path()
            val fill = Path()
            samples.forEachIndexed { index, sample ->
                val x = xFor(sample)
                val y = yFor(sample)
                if (index == 0) {
                    line.moveTo(x, y)
                    fill.moveTo(x, height)
                    fill.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    fill.lineTo(x, y)
                }
            }
            fill.lineTo(xFor(samples.last()), height)
            fill.close()

            drawPath(path = fill, color = fillColor)
            drawPath(path = line, color = lineColor, style = Stroke(width = 3.dp.toPx()))
            drawLine(
                color = lineColor.copy(alpha = 0.3f),
                start = Offset(0f, height),
                end = Offset(width, height),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}
