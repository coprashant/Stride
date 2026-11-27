package com.stride.app.domain

import com.stride.app.domain.logic.ProgressTrendCalculator
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.DualDate
import com.stride.app.domain.model.StatsPeriod
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressTrendCalculatorTest {

    @Test
    fun monthShowsDailyBucketsAndAggregatesActivityMetrics() {
        val today = LocalDate.of(2026, 11, 15)
        val activity = activity(today, distanceMeters = 2_500.0, movingTimeMillis = 600_000L)
        val points = ProgressTrendCalculator.calculate(
            activities = listOf(activity),
            history = listOf(
                steps(LocalDate.of(2026, 11, 1), 1_000),
                steps(today, 500)
            ),
            period = StatsPeriod.MONTH,
            today = today,
            firstDay = DayOfWeek.SUNDAY
        )

        assertEquals(15, points.size)
        assertEquals(1_000.0, points.first().steps, 0.0)
        assertEquals(0.0, points[1].steps, 0.0)
        assertEquals(500.0, points.last().steps, 0.0)
        assertEquals(2_500.0, points.last().distanceMeters, 0.0)
        assertEquals(600_000L, points.last().movingTimeMillis)
        assertEquals(1, points.last().activityCount)
    }

    @Test
    fun yearShowsMonthlyAverageStepsThroughCurrentMonth() {
        val today = LocalDate.of(2026, 4, 10)
        val points = ProgressTrendCalculator.calculate(
            activities = emptyList(),
            history = listOf(
                steps(LocalDate.of(2026, 1, 10), 31_000),
                steps(today, 10_000)
            ),
            period = StatsPeriod.YEAR,
            today = today,
            firstDay = DayOfWeek.SUNDAY
        )

        assertEquals(4, points.size)
        assertEquals(1_000.0, points[0].steps, 0.0)
        assertEquals(0.0, points[1].steps, 0.0)
        assertEquals(1_000.0, points.last().steps, 0.0)
        assertEquals(LocalDate.of(2026, 4, 1), points.last().startDate)
    }

    @Test
    fun weekUsesTheConfiguredFirstDay() {
        val today = LocalDate.of(2026, 11, 15)
        val points = ProgressTrendCalculator.calculate(
            activities = emptyList(),
            history = emptyList(),
            period = StatsPeriod.WEEK,
            today = today,
            firstDay = DayOfWeek.MONDAY
        )

        assertEquals(7, points.size)
        assertEquals(LocalDate.of(2026, 11, 9), points.first().startDate)
        assertEquals(today, points.last().startDate)
    }

    private fun steps(date: LocalDate, count: Int) = DailySteps(
        date = DualDate(date, null),
        steps = count,
        goal = 10_000
    )

    private fun activity(date: LocalDate, distanceMeters: Double, movingTimeMillis: Long) = Activity(
        id = 1L,
        type = ActivityType.WALK,
        title = "Walk",
        startTime = 0L,
        endTime = 1L,
        pausedAt = null,
        pausedTotalMillis = 0L,
        distanceMeters = distanceMeters,
        movingTimeMillis = movingTimeMillis,
        elevationGainMeters = 0.0,
        maxSpeedMps = 0.0,
        caloriesKcal = 0,
        date = DualDate(date, null)
    )
}
