package com.stride.app.ui.dashboard.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DailySteps
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.primaryDay
import com.stride.app.ui.format.secondaryDay
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

private val BarAreaHeight = 110.dp
private val ValueLabelHeight = 18.dp

@Composable
fun WeeklyBarChart(days: List<DailySteps>, goal: Int, modifier: Modifier = Modifier) {
    val mode = LocalCalendarMode.current
    val maxValue = max(days.maxOfOrNull { it.steps } ?: 0, goal).coerceAtLeast(1)
    val goalLineColor = MaterialTheme.colorScheme.tertiary

    StrideCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.weekly_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.weekly_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BarAreaHeight + ValueLabelHeight)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height - (goal.toFloat() / maxValue) * BarAreaHeight.toPx()
                    drawLine(
                        color = goalLineColor.copy(alpha = 0.7f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEachIndexed { index, day ->
                        Bar(
                            day = day,
                            fraction = day.steps.toFloat() / maxValue,
                            index = index,
                            isToday = index == days.lastIndex,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                days.forEach { day ->
                    DayLabels(day = day, mode = mode, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Bar(
    day: DailySteps,
    fraction: Float,
    index: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    // Bars grow from zero one after another the first time they appear
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val maxBar: Dp = BarAreaHeight
    val targetHeight = when {
        !started -> 0.dp
        day.steps > 0 -> (maxBar * fraction).coerceAtLeast(6.dp)
        else -> 3.dp
    }
    val barHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = tween(durationMillis = 700, delayMillis = index * 70, easing = FastOutSlowInEasing),
        label = "weeklyBarHeight"
    )

    val colors = MaterialTheme.colorScheme
    val barColor = when {
        day.steps >= day.goal -> colors.tertiary
        isToday -> colors.primary
        else -> colors.primary.copy(alpha = 0.5f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = compactCount(day.steps),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.height(ValueLabelHeight)
        )
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                .background(barColor)
        )
    }
}

@Composable
private fun DayLabels(day: DailySteps, mode: CalendarMode, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = day.date.ad.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface
        )
        Text(
            text = Formatters.number(day.date.primaryDay(mode)),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface
        )
        Text(
            text = day.date.secondaryDay(mode)?.let { Formatters.number(it) } ?: "-",
            style = MaterialTheme.typography.labelSmall,
            color = colors.tertiary
        )
    }
}

private fun compactCount(steps: Int): String {
    return if (steps >= 1000) {
        String.format(Locale.getDefault(), "%.1fk", steps / 1000.0)
    } else {
        Formatters.number(steps)
    }
}
