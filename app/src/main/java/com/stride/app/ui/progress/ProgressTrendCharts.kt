package com.stride.app.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.logic.ProgressTrendPoint
import com.stride.app.domain.model.StatsPeriod
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.distanceUnitLabel
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToLong

private enum class ActivityTrendMetric { DISTANCE, MOVING_TIME }

@Composable
fun ProgressStepsTrendCard(
    points: List<ProgressTrendPoint>,
    period: StatsPeriod,
    goal: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(R.string.progress_steps_title)
    val goalLabel = stringResource(
        R.string.progress_steps_goal,
        Formatters.groupedNumber(goal.toLong())
    )
    val values = points.map { it.steps }
    val description = buildString {
        append(title)
        append(". ")
        append(goalLabel)
        append(". ")
        append(
            points.joinToString(separator = ". ") {
                "${pointLabel(it.startDate, period)}: ${Formatters.groupedNumber(it.steps.roundToLong())}"
            }
        )
    }

    StrideCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.tertiary)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = goalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            if (period == StatsPeriod.YEAR) {
                Text(
                    text = stringResource(R.string.progress_steps_average),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(
                    R.string.progress_chart_peak,
                    Formatters.groupedNumber((values.maxOrNull() ?: 0.0).roundToLong())
                ),
                modifier = Modifier.align(Alignment.End),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            ProgressChartPlot(
                values = values,
                labels = points.map { pointLabel(it.startDate, period) },
                showEveryLabel = period != StatsPeriod.MONTH,
                lineChart = true,
                goal = goal.toDouble(),
                color = colors.primary,
                accessibilityDescription = description
            )
        }
    }
}

@Composable
fun ProgressActivityTrendCard(
    points: List<ProgressTrendPoint>,
    period: StatsPeriod,
    modifier: Modifier = Modifier
) {
    var metric by rememberSaveable { mutableStateOf(ActivityTrendMetric.DISTANCE) }
    val units = LocalUnitSystem.current
    val distanceUnit = distanceUnitLabel()
    val colors = MaterialTheme.colorScheme
    val title = stringResource(R.string.progress_activity_title)
    val hasActivities = points.any { it.activityCount > 0 }
    val values = points.map {
        when (metric) {
            ActivityTrendMetric.DISTANCE -> it.distanceMeters
            ActivityTrendMetric.MOVING_TIME -> it.movingTimeMillis.toDouble()
        }
    }
    val formatValue: (Double) -> String = { value ->
        when (metric) {
            ActivityTrendMetric.DISTANCE ->
                "${Formatters.distanceValue(value, units)} $distanceUnit"
            ActivityTrendMetric.MOVING_TIME -> Formatters.duration(value.roundToLong())
        }
    }
    val description = buildString {
        append(title)
        append(". ")
        append(
            points.joinToString(separator = ". ") { point ->
                "${pointLabel(point.startDate, period)}: " +
                    formatValue(
                        when (metric) {
                            ActivityTrendMetric.DISTANCE -> point.distanceMeters
                            ActivityTrendMetric.MOVING_TIME -> point.movingTimeMillis.toDouble()
                        }
                    )
            }
        )
    }

    StrideCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = metric == ActivityTrendMetric.DISTANCE,
                    onClick = { metric = ActivityTrendMetric.DISTANCE },
                    label = { Text(stringResource(R.string.progress_activity_distance)) }
                )
                FilterChip(
                    selected = metric == ActivityTrendMetric.MOVING_TIME,
                    onClick = { metric = ActivityTrendMetric.MOVING_TIME },
                    label = { Text(stringResource(R.string.progress_activity_time)) }
                )
            }
            if (hasActivities) {
                Text(
                    text = stringResource(
                        R.string.progress_chart_peak,
                        formatValue(values.maxOrNull() ?: 0.0)
                    ),
                    modifier = Modifier.align(Alignment.End),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                ProgressChartPlot(
                    values = values,
                    labels = points.map { pointLabel(it.startDate, period) },
                    showEveryLabel = period != StatsPeriod.MONTH,
                    lineChart = false,
                    color = colors.secondary,
                    accessibilityDescription = description
                )
            } else {
                Text(
                    text = stringResource(R.string.progress_activity_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProgressChartPlot(
    values: List<Double>,
    labels: List<String>,
    showEveryLabel: Boolean,
    lineChart: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    goal: Double? = null,
    accessibilityDescription: String
) {
    val colors = MaterialTheme.colorScheme
    val maxValue = maxOf(goal ?: 0.0, values.maxOrNull() ?: 0.0).coerceAtLeast(1.0) * 1.12

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .semantics { contentDescription = accessibilityDescription }
        ) {
            val baseline = size.height - 2.dp.toPx()
            val goalY = goal?.let { baseline * (1f - (it / maxValue).toFloat()) }

            for (line in 0..3) {
                val y = baseline * (1f - line / 3f)
                drawLine(
                    color = colors.outlineVariant.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            if (goalY != null) {
                drawLine(
                    color = colors.tertiary,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                )
            }

            if (values.isNotEmpty() && lineChart) {
                val slotWidth = size.width / values.size
                val path = Path()
                values.forEachIndexed { index, value ->
                    val point = Offset(
                        x = slotWidth * (index + 0.5f),
                        y = baseline * (1f - (value / maxValue).toFloat())
                    )
                    if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
                }
                drawPath(path, color, style = Stroke(width = 2.5.dp.toPx()))
                values.forEachIndexed { index, value ->
                    drawCircle(
                        color = color,
                        radius = 3.dp.toPx(),
                        center = Offset(
                            x = slotWidth * (index + 0.5f),
                            y = baseline * (1f - (value / maxValue).toFloat())
                        )
                    )
                }
            } else if (values.isNotEmpty()) {
                val slotWidth = size.width / values.size
                val barWidth = (slotWidth * 0.56f).coerceAtLeast(2.dp.toPx())
                values.forEachIndexed { index, value ->
                    val height = (baseline * (value / maxValue).toFloat()).coerceAtLeast(0f)
                    if (height > 0f) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(
                                x = slotWidth * index + (slotWidth - barWidth) / 2f,
                                y = baseline - height
                            ),
                            size = Size(barWidth, height),
                            cornerRadius = CornerRadius(barWidth / 2f)
                        )
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (showEveryLabel || index % 7 == 0 || index == labels.lastIndex) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun pointLabel(date: java.time.LocalDate, period: StatsPeriod): String {
    val locale = Locale.getDefault()
    return when (period) {
        StatsPeriod.WEEK -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
        StatsPeriod.MONTH -> Formatters.number(date.dayOfMonth)
        StatsPeriod.YEAR -> Month.of(date.monthValue).getDisplayName(TextStyle.SHORT, locale)
    }
}
