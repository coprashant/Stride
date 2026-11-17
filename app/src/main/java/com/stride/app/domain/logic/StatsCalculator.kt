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

    fun calculate(
        activities: List<Activity>,
        history: List<DailySteps>,
        period: StatsPeriod,
        today: LocalDate,
        firstDay: DayOfWeek = DayOfWeek.SUNDAY
    ): PeriodStats {
        val range = range(period, today, firstDay)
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
