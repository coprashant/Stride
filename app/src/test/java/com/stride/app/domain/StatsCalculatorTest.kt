package com.stride.app.domain

import com.stride.app.domain.logic.StatsCalculator
import com.stride.app.domain.model.StatsPeriod
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {

    // 15 November 2026 is a Sunday
    private val sunday = LocalDate.of(2026, 11, 15)

    @Test
    fun weekStartingSundayBeginsOnTheSameDay() {
        val range = StatsCalculator.range(StatsPeriod.WEEK, sunday, DayOfWeek.SUNDAY)
        assertEquals(sunday, range.start)
    }

    @Test
    fun weekStartingMondayBeginsSixDaysBefore() {
        val range = StatsCalculator.range(StatsPeriod.WEEK, sunday, DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 11, 9), range.start)
    }

    @Test
    fun weekStartingSaturdayBeginsOneDayBefore() {
        val range = StatsCalculator.range(StatsPeriod.WEEK, sunday, DayOfWeek.SATURDAY)
        assertEquals(LocalDate.of(2026, 11, 14), range.start)
    }

    @Test
    fun monthAndYearStartOnTheFirst() {
        assertEquals(LocalDate.of(2026, 11, 1), StatsCalculator.range(StatsPeriod.MONTH, sunday).start)
        assertEquals(LocalDate.of(2026, 1, 1), StatsCalculator.range(StatsPeriod.YEAR, sunday).start)
    }

    @Test
    fun weeklyComparisonMatchesTheCurrentWeekToDate() {
        val range = StatsCalculator.comparisonRange(StatsPeriod.WEEK, sunday, DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 11, 2), range?.start)
        assertEquals(LocalDate.of(2026, 11, 8), range?.end)
    }

    @Test
    fun monthlyComparisonClampsToPreviousMonthLength() {
        val range = StatsCalculator.comparisonRange(
            StatsPeriod.MONTH,
            LocalDate.of(2026, 3, 31)
        )
        assertEquals(LocalDate.of(2026, 2, 1), range?.start)
        assertEquals(LocalDate.of(2026, 2, 28), range?.end)
    }
}
