package com.stride.app.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.domain.logic.AchievementEvaluator
import com.stride.app.domain.logic.CalendarMonthBuilder
import com.stride.app.domain.logic.PersonalRecordsCalculator
import com.stride.app.domain.logic.StatsCalculator
import com.stride.app.domain.logic.StreakCalculator
import com.stride.app.domain.model.Achievement
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.CalendarMonth
import com.stride.app.domain.model.PeriodStats
import com.stride.app.domain.model.PersonalRecords
import com.stride.app.domain.model.StatsPeriod
import com.stride.app.domain.model.StreakInfo
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.repository.StepRepository
import com.stride.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Month position relative to the current month in one calendar
private data class MonthCursor(val mode: CalendarMode, val offset: Int)

data class ProgressUiState(
    val isLoading: Boolean = true,
    val streak: StreakInfo = StreakInfo(0, 0),
    val period: StatsPeriod = StatsPeriod.WEEK,
    val stats: PeriodStats = PeriodStats(0, 0.0, 0L, 0.0, 0, 0L),
    val calendarMode: CalendarMode = CalendarMode.AD,
    val firstDay: DayOfWeek = DayOfWeek.SUNDAY,
    val calendar: CalendarMonth? = null,
    val records: PersonalRecords = PersonalRecords(null, null, null, null, null, null),
    val achievements: List<Achievement> = emptyList(),
    val bsAvailable: Boolean = false
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    activityRepository: ActivityRepository,
    stepRepository: StepRepository,
    private val settingsRepository: SettingsRepository,
    private val calendarBuilder: CalendarMonthBuilder,
    private val converter: BsDateConverter,
    private val dateProvider: AdDateProvider,
    private val widgetUpdater: WidgetUpdater,
    dispatchers: DispatcherProvider
) : ViewModel() {

    private val period = MutableStateFlow(StatsPeriod.WEEK)
    private val cursor = MutableStateFlow(MonthCursor(CalendarMode.AD, 0))

    val uiState: StateFlow<ProgressUiState> = combine(
        activityRepository.observeFinished(),
        stepRepository.observeHistory(),
        settingsRepository.settings,
        period,
        cursor
    ) { activities, history, settings, selectedPeriod, monthCursor ->
        val today = dateProvider.today()
        val bsToday = converter.toBs(today)
        // The calendar follows the primary calendar from settings and falls back to AD outside the BS table
        val mode = if (settings.calendarMode == CalendarMode.BS && bsToday != null) CalendarMode.BS else CalendarMode.AD
        val offset = if (monthCursor.mode == mode) monthCursor.offset else 0
        val (year, month) = if (mode == CalendarMode.BS && bsToday != null) {
            shift(bsToday.year, bsToday.month, offset)
        } else {
            shift(today.year, today.monthValue, offset)
        }
        val streak = StreakCalculator.calculate(history, today)

        ProgressUiState(
            isLoading = false,
            streak = streak,
            period = selectedPeriod,
            stats = StatsCalculator.calculate(activities, history, selectedPeriod, today, settings.firstDayOfWeek),
            calendarMode = mode,
            firstDay = settings.firstDayOfWeek,
            calendar = calendarBuilder.build(
                mode = mode,
                year = year,
                month = month,
                stepsByDate = history.associateBy { it.date.ad },
                today = today,
                defaultGoal = settings.goal,
                firstDay = settings.firstDayOfWeek
            ),
            records = PersonalRecordsCalculator.calculate(activities, history),
            achievements = AchievementEvaluator.evaluate(history, activities, streak),
            bsAvailable = bsToday != null
        )
    }
        .flowOn(dispatchers.default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProgressUiState()
        )

    fun setPeriod(value: StatsPeriod) {
        period.value = value
    }

    // The same setting is used in the settings page so the whole app follows it
    fun setMode(mode: CalendarMode) {
        cursor.value = MonthCursor(mode, 0)
        viewModelScope.launch {
            settingsRepository.update { it.copy(calendarMode = mode) }
            widgetUpdater.refresh(force = true)
        }
    }

    fun previousMonth() = moveMonth(-1)

    fun nextMonth() = moveMonth(1)

    private fun moveMonth(delta: Int) {
        val mode = uiState.value.calendarMode
        val current = cursor.value
        val base = if (current.mode == mode) current.offset else 0
        cursor.value = MonthCursor(mode, base + delta)
    }

    private fun shift(year: Int, month: Int, offset: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + offset
        return Math.floorDiv(total, 12) to Math.floorMod(total, 12) + 1
    }
}
