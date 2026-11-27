package com.stride.app.domain.logic

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.StatsPeriod
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class ProgressTrendPoint(
    val startDate: LocalDate,
    val steps: Double,
    val distanceMeters: Double,
    val movingTimeMillis: Long,
    val activityCount: Int
)

object ProgressTrendCalculator {

    fun calculate(
        activities: List<Activity>,
        history: List<DailySteps>,
        period: StatsPeriod,
        today: LocalDate,
        firstDay: DayOfWeek
    ): List<ProgressTrendPoint> {
        val buckets = when (period) {
            StatsPeriod.WEEK, StatsPeriod.MONTH -> {
                val range = StatsCalculator.range(period, today, firstDay)
                generateSequence(range.start) { date ->
                    date.plusDays(1).takeUnless { it.isAfter(range.end) }
                }.map { StatsCalculator.DateRange(it, it) }.toList()
            }
            StatsPeriod.YEAR -> (1..today.monthValue).map { month ->
                val yearMonth = YearMonth.of(today.year, month)
                StatsCalculator.DateRange(
                    start = yearMonth.atDay(1),
                    end = minOf(yearMonth.atEndOfMonth(), today)
                )
            }
        }

        return buckets.map { bucket ->
            val days = history.filter { it.date.ad in bucket }
            val sessions = activities.filter { it.date.ad in bucket }
            val steps = days.sumOf { it.steps.toDouble() }
            ProgressTrendPoint(
                startDate = bucket.start,
                steps = if (period == StatsPeriod.YEAR) {
                    steps / (ChronoUnit.DAYS.between(bucket.start, bucket.end) + 1)
                } else {
                    steps
                },
                distanceMeters = sessions.sumOf { it.distanceMeters },
                movingTimeMillis = sessions.sumOf { it.movingTimeMillis },
                activityCount = sessions.size
            )
        }
    }
}
