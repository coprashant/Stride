package com.stride.app.domain

import com.stride.app.domain.logic.StreakCalculator
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.DualDate
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 11, 15)

    private fun day(offset: Long, steps: Int, goal: Int = 10_000) = DailySteps(
        date = DualDate(today.minusDays(offset), null),
        steps = steps,
        goal = goal
    )

    @Test
    fun noHistoryMeansNoStreak() {
        val info = StreakCalculator.calculate(emptyList(), today)
        assertEquals(0, info.current)
        assertEquals(0, info.best)
    }

    @Test
    fun streakCountsBackFromToday() {
        val info = StreakCalculator.calculate(listOf(day(0, 11_000), day(1, 12_000), day(2, 10_000)), today)
        assertEquals(3, info.current)
        assertEquals(3, info.best)
    }

    @Test
    fun streakSurvivesWhenTodayIsNotFinished() {
        val info = StreakCalculator.calculate(listOf(day(0, 3_000), day(1, 12_000), day(2, 10_000)), today)
        assertEquals(2, info.current)
    }

    @Test
    fun missedDayBreaksCurrentStreakButKeepsBest() {
        val history = listOf(day(0, 10_000), day(2, 10_000), day(3, 10_000), day(4, 10_000), day(5, 10_000))
        val info = StreakCalculator.calculate(history, today)
        assertEquals(1, info.current)
        assertEquals(4, info.best)
    }

    @Test
    fun eachDayUsesItsOwnStoredGoal() {
        val info = StreakCalculator.calculate(listOf(day(0, 5_000, goal = 5_000), day(1, 5_000, goal = 8_000)), today)
        assertEquals(1, info.current)
    }

    @Test
    fun weekStripCoversLastSevenDaysEndingToday() {
        val info = StreakCalculator.calculate(listOf(day(0, 10_000), day(1, 2_000), day(2, 10_000), day(9, 10_000)), today)
        assertEquals(7, info.week.size)
        assertEquals(today.minusDays(6), info.week.first().date)
        assertEquals(today, info.week.last().date)
        assertEquals(listOf(false, false, false, false, true, false, true), info.week.map { it.met })
        assertTrue(info.todayDone)
    }

    @Test
    fun openTodayKeepsStreakButIsNotDone() {
        val info = StreakCalculator.calculate(listOf(day(0, 3_000), day(1, 12_000)), today)
        assertFalse(info.todayDone)
        assertEquals(1, info.current)
        assertFalse(info.week.last().met)
    }

    @Test
    fun emptyHistoryStillHasAnOpenWeek() {
        val info = StreakCalculator.calculate(emptyList(), today)
        assertEquals(7, info.week.size)
        assertFalse(info.todayDone)
        assertTrue(info.week.none { it.met })
    }
}
