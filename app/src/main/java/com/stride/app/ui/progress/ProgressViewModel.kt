package com.stride.app.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.domain.logic.AchievementEvaluator
import com.stride.app.domain.logic.CalendarMonthBuilder
import com.stride.app.domain.logic.PersonalRecordsCalculator
import com.stride.app.domain.logic.ProgressTrendCalculator
import com.stride.app.domain.logic.ProgressTrendPoint
import com.stride.app.domain.logic.StatsCalculator
import com.stride.app.domain.logic.StreakCalculator
import com.stride.app.domain.model.Achievement
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.CalendarMonth
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.PeriodStats
import com.stride.app.domain.model.PersonalRecords
import com.stride.app.domain.model.StatsPeriod
import com.stride.app.domain.model.StreakInfo
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.repository.StepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

private data class MonthCursor(
    val mode: CalendarMode,
    val offset: Int,
    val followsGlobal: Boolean = true
)

// Keeps the last result and returns it again while the inputs are equal
// Changing the month or the period then leaves the other parts untouched
private class Cached<T> {
    private var inputs: List<Any?>? = null
    private var value: T? = null

    @Suppress("UNCHECKED_CAST")
    fun get(vararg key: Any?, compute: () -> T): T {
        val wanted = key.asList()
        if (inputs == wanted) return value as T
        return compute().also {
            value = it
            inputs = wanted
        }
    }
}

data class ProgressUiState(
    val isLoading: Boolean = true,
    val streak: StreakInfo = StreakInfo(0, 0),
    val period: StatsPeriod = StatsPeriod.WEEK,
    val stepGoal: Int = 10_000,
    val stats: PeriodStats = PeriodStats(0, 0.0, 0L, 0.0, 0, 0L),
    val previousStats: PeriodStats = PeriodStats(0, 0.0, 0L, 0.0, 0, 0L),
    val trend: List<ProgressTrendPoint> = emptyList(),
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
    settingsRepository: SettingsRepository,
    private val calendarBuilder: CalendarMonthBuilder,
    private val converter: BsDateConverter,
    private val dateProvider: AdDateProvider,
    dispatchers: DispatcherProvider
) : ViewModel() {

    private val period = MutableStateFlow(StatsPeriod.WEEK)
    private val cursor = MutableStateFlow(MonthCursor(CalendarMode.AD, 0))

    private val streakCache = Cached<StreakInfo>()
    private val stepsByDateCache = Cached<Map<LocalDate, DailySteps>>()
    private val statsCache = Cached<PeriodStats>()
    private val trendCache = Cached<List<ProgressTrendPoint>>()
    private val previousStatsCache = Cached<PeriodStats>()
    private val calendarCache = Cached<CalendarMonth?>()
    private val recordsCache = Cached<PersonalRecords>()
    private val achievementsCache = Cached<List<Achievement>>()

    val uiState: StateFlow<ProgressUiState> = combine(
        activityRepository.observeFinished(),
        stepRepository.observeHistory(),
        settingsRepository.settings,
        period,
        cursor
    ) { activities, history, settings, selectedPeriod, monthCursor ->
        val today = dateProvider.today()
        val bsToday = converter.toBs(today)
        val selectedMode = if (monthCursor.followsGlobal) settings.calendarMode else monthCursor.mode
        val mode = if (selectedMode == CalendarMode.BS && bsToday != null) CalendarMode.BS else CalendarMode.AD
        val offset = if (monthCursor.mode == mode) monthCursor.offset else 0
        val (year, month) = if (mode == CalendarMode.BS && bsToday != null) {
            shift(bsToday.year, bsToday.month, offset)
        } else {
            shift(today.year, today.monthValue, offset)
        }
        val firstDay = settings.firstDayOfWeek
        val comparisonRange = StatsCalculator.comparisonRange(selectedPeriod, today, firstDay)

        // Each part is rebuilt only when its own inputs change
        val streak = streakCache.get(history, today) { StreakCalculator.calculate(history, today) }
        val stepsByDate = stepsByDateCache.get(history) { history.associateBy { it.date.ad } }

        ProgressUiState(
            isLoading = false,
            streak = streak,
            period = selectedPeriod,
            stepGoal = settings.goal,
            stats = statsCache.get(activities, history, selectedPeriod, today, firstDay) {
                StatsCalculator.calculate(activities, history, selectedPeriod, today, firstDay)
            },
            trend = trendCache.get(activities, history, selectedPeriod, today, firstDay) {
                ProgressTrendCalculator.calculate(
                    activities = activities,
                    history = history,
                    period = selectedPeriod,
                    today = today,
                    firstDay = firstDay
                )
            },
            previousStats = comparisonRange?.let { range ->
                previousStatsCache.get(activities, history, range) {
                    StatsCalculator.calculate(activities, history, range)
                }
            } ?: PeriodStats(0, 0.0, 0L, 0.0, 0, 0L),
            calendarMode = mode,
            firstDay = firstDay,
            calendar = calendarCache.get(stepsByDate, mode, year, month, today, settings.goal, firstDay) {
                calendarBuilder.build(
                    mode = mode,
                    year = year,
                    month = month,
                    stepsByDate = stepsByDate,
                    today = today,
                    defaultGoal = settings.goal,
                    firstDay = firstDay
                )
            },
            records = recordsCache.get(activities, history) {
                PersonalRecordsCalculator.calculate(activities, history)
            },
            achievements = achievementsCache.get(history, activities, streak) {
                AchievementEvaluator.evaluate(history, activities, streak)
            },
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

    fun setMode(mode: CalendarMode) {
        cursor.value = MonthCursor(mode, 0, followsGlobal = false)
    }

    fun previousMonth() = moveMonth(-1)

    fun nextMonth() = moveMonth(1)

    private fun moveMonth(delta: Int) {
        val mode = uiState.value.calendarMode
        val current = cursor.value
        val base = if (current.mode == mode) current.offset else 0
        cursor.value = current.copy(mode = mode, offset = base + delta)
    }

    private fun shift(year: Int, month: Int, offset: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + offset
        return Math.floorDiv(total, 12) to Math.floorMod(total, 12) + 1
    }
}
