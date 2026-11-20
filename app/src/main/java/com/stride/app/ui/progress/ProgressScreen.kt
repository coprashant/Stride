package com.stride.app.ui.progress

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.domain.model.BsDate
import com.stride.app.domain.model.CalendarDay
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.CalendarMonth
import com.stride.app.domain.model.DualDate
import com.stride.app.domain.model.PersonalRecords
import com.stride.app.domain.model.StatsPeriod
import com.stride.app.ui.common.Appear
import com.stride.app.ui.common.DayDetail
import com.stride.app.ui.common.DayDetailSheet
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StatTile
import com.stride.app.ui.common.StreakCard
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.distanceUnitLabel
import com.stride.app.ui.format.elevationUnitLabel
import com.stride.app.ui.format.paceUnitLabel
import com.stride.app.ui.format.primaryLong
import com.stride.app.ui.format.primaryMedium
import com.stride.app.ui.format.speedUnitLabel
import java.util.Locale

@Composable
fun ProgressScreen(viewModel: ProgressViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Saved as a day count so the open sheet survives rotation
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = NoInsets,
        topBar = { StrideTopBar(title = stringResource(R.string.progress_title)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Appear(index = 0) { StreakCard(streak = state.streak) }

            Appear(index = 1) {
                SummaryCard(state = state, onPeriodChange = viewModel::setPeriod)
            }

            Appear(index = 2) {
                CalendarCard(
                    month = state.calendar,
                    mode = state.calendarMode,
                    firstDay = state.firstDay,
                    bsAvailable = state.bsAvailable,
                    onModeChange = viewModel::setMode,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth,
                    onDayClick = { day -> selectedDay = day.date.toEpochDay() }
                )
            }

            Appear(index = 3) { RecordsCard(records = state.records) }

            Appear(index = 4) { AchievementsSection(achievements = state.achievements) }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // The sheet reads the live month so it follows new steps while it is open
    val month = state.calendar
    val day = selectedDay?.let { key -> month?.days?.firstOrNull { it.date.toEpochDay() == key } }
    if (month != null && day != null) {
        DayDetailSheet(
            detail = DayDetail(
                date = day.date,
                dateText = dayText(month, day, Locale.getDefault()),
                steps = day.steps,
                goal = day.goal,
                isToday = day.isToday
            ),
            onDismiss = { selectedDay = null }
        )
    }
}

// Date text in the calendar that the step calendar shows right now
private fun dayText(month: CalendarMonth, day: CalendarDay, locale: Locale): String {
    val bs = if (month.mode == CalendarMode.BS) BsDate(month.year, month.month, day.day) else null
    return DualDate(ad = day.date, bs = bs).primaryLong(month.mode, locale)
}

@Composable
private fun SummaryCard(state: ProgressUiState, onPeriodChange: (StatsPeriod) -> Unit) {
    val units = LocalUnitSystem.current
    val stats = state.stats

    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodChip(StatsPeriod.WEEK, R.string.period_week, state.period, onPeriodChange)
                PeriodChip(StatsPeriod.MONTH, R.string.period_month, state.period, onPeriodChange)
                PeriodChip(StatsPeriod.YEAR, R.string.period_year, state.period, onPeriodChange)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.summary_activities),
                    value = Formatters.number(stats.activityCount),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.summary_distance),
                    value = Formatters.distanceValue(stats.distanceMeters, units),
                    unit = distanceUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.summary_time),
                    value = Formatters.duration(stats.movingTimeMillis),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.summary_elevation),
                    value = Formatters.elevationValue(stats.elevationGainMeters, units),
                    unit = elevationUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.summary_steps),
                    value = Formatters.groupedNumber(stats.steps),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.summary_calories),
                    value = Formatters.groupedNumber(stats.caloriesKcal.toLong()),
                    unit = stringResource(R.string.unit_kcal),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PeriodChip(
    period: StatsPeriod,
    labelRes: Int,
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit
) {
    FilterChip(
        selected = selected == period,
        onClick = { onSelect(period) },
        label = { Text(text = stringResource(labelRes)) }
    )
}

@Composable
private fun RecordsCard(records: PersonalRecords) {
    val units = LocalUnitSystem.current
    val mode = LocalCalendarMode.current
    val locale = Locale.getDefault()

    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.records_title),
                style = MaterialTheme.typography.titleMedium
            )
            if (records.isEmpty) {
                Text(
                    text = stringResource(R.string.records_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            records.longestDistance?.let {
                RecordRow(
                    label = stringResource(R.string.record_longest_distance),
                    value = Formatters.distanceValue(it.distanceMeters, units) + " " + distanceUnitLabel(),
                    subtitle = it.date.primaryMedium(mode, locale)
                )
            }
            records.longestTime?.let {
                RecordRow(
                    label = stringResource(R.string.record_longest_time),
                    value = Formatters.duration(it.movingTimeMillis),
                    subtitle = it.date.primaryMedium(mode, locale)
                )
            }
            records.biggestClimb?.let {
                RecordRow(
                    label = stringResource(R.string.record_biggest_climb),
                    value = Formatters.elevationValue(it.elevationGainMeters, units) + " " + elevationUnitLabel(),
                    subtitle = it.date.primaryMedium(mode, locale)
                )
            }
            records.fastestRun?.let {
                RecordRow(
                    label = stringResource(R.string.record_fastest_run),
                    value = Formatters.paceValue(it.avgPaceSecPerKm, units) + " " + paceUnitLabel(),
                    subtitle = it.date.primaryMedium(mode, locale)
                )
            }
            records.fastestRide?.let {
                RecordRow(
                    label = stringResource(R.string.record_fastest_ride),
                    value = Formatters.speedValue(it.avgSpeedMps, units) + " " + speedUnitLabel(),
                    subtitle = it.date.primaryMedium(mode, locale)
                )
            }
            records.mostStepsDay?.let {
                RecordRow(
                    label = stringResource(R.string.record_most_steps),
                    value = Formatters.groupedNumber(it.steps.toLong()),
                    subtitle = it.date.primaryMedium(mode, locale)
                )
            }
        }
    }
}

@Composable
private fun RecordRow(label: String, value: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}