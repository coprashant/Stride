package com.stride.app.ui.dashboard.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DailySteps
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.primaryDay
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

private val BarAreaHeight = 116.dp
private val ValueLabelHeight = 18.dp

@Composable
fun WeeklyBarChart(
    days: List<DailySteps>,
    goal: Int,
    showTable: Boolean,
    onShowTableChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onDayClick: (DailySteps) -> Unit = {}
) {
    val mode = LocalCalendarMode.current
    val maxValue = max(days.maxOfOrNull { it.steps } ?: 0, goal).coerceAtLeast(1)
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.weekly_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false, true).forEach { table ->
                    val selected = showTable == table
                    FilterChip(
                        selected = selected,
                        onClick = { onShowTableChange(table) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryContainer,
                            selectedLabelColor = colors.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.outlineVariant,
                            selectedBorderColor = colors.primary
                        ),
                        label = {
                            Text(
                                stringResource(if (table) R.string.weekly_view_table else R.string.weekly_view_chart)
                            )
                        }
                    )
                }
            }

        }

        AnimatedContent(
            targetState = showTable,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 10 }) togetherWith
                    fadeOut(tween(120))
            },
            label = "weeklyChartTable"
        ) { table ->
            if (table) {
                WeeklyStepsTable(days = days, mode = mode, onDayClick = onDayClick)
            } else {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(BarAreaHeight + ValueLabelHeight)
                    ) {
                        val y = size.height - (goal.toFloat() / maxValue) * BarAreaHeight.toPx()
                        drawLine(
                            color = colors.tertiary,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        )
                    }
                    // Tappable daily columns aligned above their day and date labels
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        days.forEachIndexed { index, day ->
                            DayColumn(
                                day = day,
                                fraction = day.steps.toFloat() / maxValue,
                                index = index,
                                isToday = index == days.lastIndex,
                                mode = mode,
                                onClick = { onDayClick(day) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyStepsTable(
    days: List<DailySteps>,
    mode: CalendarMode,
    onDayClick: (DailySteps) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TableCell(stringResource(R.string.weekly_table_day), Modifier.weight(1.4f), TextAlign.Start, true)
            TableCell(stringResource(R.string.weekly_table_steps), Modifier.weight(1f), TextAlign.End, true)
            TableCell(stringResource(R.string.weekly_table_goal), Modifier.weight(1f), TextAlign.End, true)
        }
        HorizontalDivider(color = colors.outlineVariant)
        days.forEachIndexed { index, day ->
            val dayLabel = day.date.ad.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) +
                " " + Formatters.number(day.date.primaryDay(mode))
            val steps = Formatters.groupedNumber(day.steps.toLong())
            val goal = Formatters.groupedNumber(day.goal.toLong())
            val description = stringResource(R.string.weekly_table_row_a11y, dayLabel, steps, goal)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(R.string.day_detail_open),
                        role = Role.Button,
                        onClick = { onDayClick(day) }
                    )
                    .semantics(mergeDescendants = true) { contentDescription = description }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableCell(dayLabel, Modifier.weight(1.4f), TextAlign.Start)
                TableCell(steps, Modifier.weight(1f), TextAlign.End)
                TableCell(goal, Modifier.weight(1f), TextAlign.End)
            }
            if (index < days.lastIndex) HorizontalDivider(color = colors.outlineVariant)
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign,
    header: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
        color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        fontWeight = if (header) FontWeight.SemiBold else null,
        textAlign = textAlign
    )
}

@Composable
private fun DayColumn(
    day: DailySteps,
    fraction: Float,
    index: Int,
    isToday: Boolean,
    mode: CalendarMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val description = stringResource(
        R.string.day_detail_a11y,
        day.date.ad.dayOfWeek.getDisplayName(TextStyle.FULL, locale) + " " +
                Formatters.number(day.date.primaryDay(mode)),
        Formatters.groupedNumber(day.steps.toLong())
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = stringResource(R.string.day_detail_open),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description }
            .padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Bar(
            day = day,
            fraction = fraction,
            index = index,
            isToday = isToday,
            modifier = Modifier.height(BarAreaHeight + ValueLabelHeight)
        )
        DayLabels(day = day, mode = mode, isToday = isToday)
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
        animationSpec = tween(durationMillis = 750, delayMillis = index * 55, easing = FastOutSlowInEasing),
        label = "weeklyBarHeight"
    )

    val colors = MaterialTheme.colorScheme
    val barColor = when {
        day.steps >= day.goal -> colors.tertiary
        isToday -> colors.primary
        else -> colors.primary
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = compactCount(day.steps),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurfaceVariant,
            modifier = Modifier.height(ValueLabelHeight)
        )
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                .background(barColor)
        )
    }
}

@Composable
private fun DayLabels(day: DailySteps, mode: CalendarMode, isToday: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val labelColor = if (isToday) colors.primary else colors.onSurface
    val labelWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = day.date.ad.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = labelWeight),
            color = labelColor
        )
        Text(
            text = Formatters.number(day.date.primaryDay(mode)),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = labelWeight,
                fontFeatureSettings = "tnum"
            ),
            color = labelColor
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