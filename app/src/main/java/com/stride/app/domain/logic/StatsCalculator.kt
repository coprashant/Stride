package com.stride.app.domain.logic

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.PeriodStats
import com.stride.app.domain.model.StatsPeriod
import java.time.DayOfWeek
import java.time.LocalDate

object StatsCalculator {

    data class DateRange(val start: LocalDate, val end: LocalDate) {
        operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)
    }

    // The first day of the week is a user setting and Sunday is the default as in Nepal
    fun range(
        period: StatsPeriod,
        today: LocalDate,
        firstDay: DayOfWeek = DayOfWeek.SUNDAY
    ): DateRange = when (period) {
        StatsPeriod.WEEK -> DateRange(today.minusDays(daysSinceWeekStart(today, firstDay).toLong()), today)
        StatsPeriod.MONTH -> DateRange(today.withDayOfMonth(1), today)
        StatsPeriod.YEAR -> DateRange(today.withDayOfYear(1), today)
    }

    fun comparisonRange(
        period: StatsPeriod,
        today: LocalDate,
        firstDay: DayOfWeek = DayOfWeek.SUNDAY
    ): DateRange? = when (period) {
        StatsPeriod.WEEK -> {
            val current = range(period, today, firstDay)
            DateRange(current.start.minusDays(7), current.end.minusDays(7))
        }
        StatsPeriod.MONTH -> {
            val previousMonth = today.minusMonths(1)
            val start = previousMonth.withDayOfMonth(1)
            val end = start.withDayOfMonth(minOf(today.dayOfMonth, start.lengthOfMonth()))
            DateRange(start, end)
        }
        StatsPeriod.YEAR -> null
    }

    fun calculate(
        activities: List<Activity>,
        history: List<DailySteps>,
        period: StatsPeriod,
        today: LocalDate,
        firstDay: DayOfWeek = DayOfWeek.SUNDAY
    ): PeriodStats = calculate(activities, history, range(period, today, firstDay))

    fun calculate(
        activities: List<Activity>,
        history: List<DailySteps>,
        range: DateRange
    ): PeriodStats {
        val inRange = activities.filter { it.date.ad in range }
        return PeriodStats(
            activityCount = inRange.size,
            distanceMeters = inRange.sumOf { it.distanceMeters },
            movingTimeMillis = inRange.sumOf { it.movingTimeMillis },
            elevationGainMeters = inRange.sumOf { it.elevationGainMeters },
            caloriesKcal = inRange.sumOf { it.caloriesKcal },
            steps = history.filter { it.date.ad in range }.sumOf { it.steps.toLong() }
        )
    }

    fun daysSinceWeekStart(date: LocalDate, firstDay: DayOfWeek): Int =
        (date.dayOfWeek.value - firstDay.value + 7) % 7
}
