package com.stride.app.ui.progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.BsDate
import com.stride.app.domain.model.CalendarDay
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.CalendarMonth
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.format.Formatters
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private fun monthKey(month: CalendarMonth): Int =
    month.year * 100 + month.month + if (month.mode == CalendarMode.BS) 1_000_000 else 0

@Composable
fun CalendarCard(
    month: CalendarMonth?,
    mode: CalendarMode,
    firstDay: DayOfWeek,
    bsAvailable: Boolean,
    onModeChange: (CalendarMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()

    StrideCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.calendar_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bsAvailable) {
                        FilterChip(
                            selected = mode == CalendarMode.BS,
                            onClick = { onModeChange(CalendarMode.BS) },
                            label = { Text(text = stringResource(R.string.calendar_mode_bs)) }
                        )
                    }
                    FilterChip(
                        selected = mode == CalendarMode.AD,
                        onClick = { onModeChange(CalendarMode.AD) },
                        label = { Text(text = stringResource(R.string.calendar_mode_ad)) }
                    )
                }
            }

            if (month != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, enabled = month.hasPrevious) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.calendar_prev)
                        )
                    }
                    Text(
                        text = monthTitle(month, locale),
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onNext, enabled = month.hasNext) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.calendar_next)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    List(7) { firstDay.plus(it.toLong()) }.forEach { day ->
                        Text(
                            text = day.getDisplayName(TextStyle.NARROW, locale),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // The grid slides sideways when the month changes and updates in place when steps change
                AnimatedContent(
                    targetState = month,
                    contentKey = { monthKey(it) },
                    transitionSpec = {
                        val direction = if (monthKey(targetState) >= monthKey(initialState)) 1 else -1
                        (slideInHorizontally(tween(280)) { it * direction / 3 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it * direction / 3 } + fadeOut(tween(160)))
                    },
                    label = "calendarMonth"
                ) { shown ->
                    MonthGrid(shown)
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(month: CalendarMonth) {
    val cells: List<CalendarDay?> = List(month.leadingBlanks) { null } + month.days
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (index in 0 until 7) {
                    DayCell(day = week.getOrNull(index), modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun monthTitle(month: CalendarMonth, locale: Locale): String {
    return when (month.mode) {
        CalendarMode.BS -> {
            val names = if (locale.language == "ne") BsDate.MONTH_NAMES_NE else BsDate.MONTH_NAMES
            names[month.month - 1] + " " + Formatters.number(month.year)
        }
        CalendarMode.AD -> {
            Month.of(month.month).getDisplayName(TextStyle.FULL, locale) + " " + Formatters.number(month.year)
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    if (day == null) {
        Box(modifier = modifier.height(58.dp))
        return
    }

    val colors = MaterialTheme.colorScheme
    val progress = if (day.goal > 0) (day.steps.toFloat() / day.goal).coerceIn(0f, 1f) else 0f
    val goalReached = day.goal > 0 && day.steps >= day.goal
    val fill = when {
        day.isFuture -> colors.surfaceContainerLow
        goalReached -> colors.tertiaryContainer
        else -> colors.primary.copy(alpha = 0.06f + 0.30f * progress)
    }

    Column(
        modifier = modifier
            .height(58.dp)
            .clip(shape)
            .background(fill)
            .then(
                if (day.isToday) Modifier.border(BorderStroke(2.dp, colors.primary), shape) else Modifier
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = Formatters.number(day.day),
            style = MaterialTheme.typography.labelLarge,
            color = if (day.isFuture) colors.onSurfaceVariant.copy(alpha = 0.5f) else colors.onSurface
        )
        if (day.otherDay != null) {
            Text(
                text = Formatters.number(day.otherDay),
                style = MaterialTheme.typography.labelSmall,
                color = colors.tertiary
            )
        }
        if (!day.isFuture && day.steps > 0) {
            Text(
                text = compact(day.steps),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private fun compact(steps: Int): String {
    return if (steps >= 1000) {
        String.format(Locale.getDefault(), "%.1fk", steps / 1000.0)
    } else {
        Formatters.number(steps)
    }
}
