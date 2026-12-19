package com.stride.app.core.math

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StepBaselineCalculatorTest {

    private val day1 = LocalDate.of(2026, 11, 15)
    private val day2 = day1.plusDays(1)

    @Test
    fun firstReadingStartsAtZero() {
        val state = StepBaselineCalculator.calculate(null, 5000L, day1)
        assertEquals(0L, state.steps)
        assertEquals(5000L, state.baseline)
    }

    @Test
    fun stepsGrowWithinTheSameDay() {
        val first = StepBaselineCalculator.calculate(null, 5000L, day1)
        val second = StepBaselineCalculator.calculate(first, 5120L, day1)
        assertEquals(120L, second.steps)
    }

    @Test
    fun rebootKeepsTodayTotalAndContinues() {
        var state = StepBaselineCalculator.calculate(null, 5000L, day1)
        state = StepBaselineCalculator.calculate(state, 5400L, day1)
        assertEquals(400L, state.steps)

        state = StepBaselineCalculator.calculate(state, 30L, day1)
        assertEquals(430L, state.steps)

        state = StepBaselineCalculator.calculate(state, 100L, day1)
        assertEquals(500L, state.steps)
    }

    @Test
    fun rebootNeverProducesNegativeSteps() {
        var state = StepBaselineCalculator.calculate(null, 9000L, day1)
        state = StepBaselineCalculator.calculate(state, 0L, day1)
        assertEquals(true, state.steps >= 0L)
    }

    @Test
    fun staleResetOnSameBootDoesNotAddSteps() {
        var state = StepBaselineCalculator.calculate(
            null,
            100_500L,
            day1,
            bootCount = 7
        )
        state = StepBaselineCalculator.calculate(
            state,
            102_000L,
            day1,
            bootCount = 7
        )
        assertEquals(1_500L, state.steps)

        state = StepBaselineCalculator.calculate(
            state,
            2_500L,
            day1,
            bootCount = 7
        )

        assertEquals(1_500L, state.steps)
        assertEquals(102_000L, state.lastRaw)
    }

    @Test
    fun lowerCounterAfterRealRebootKeepsTodaysSteps() {
        var state = StepBaselineCalculator.calculate(
            null,
            100_500L,
            day1,
            bootCount = 7
        )
        state = StepBaselineCalculator.calculate(
            state,
            102_000L,
            day1,
            bootCount = 7
        )
        state = StepBaselineCalculator.calculate(
            state,
            50L,
            day1,
            bootCount = 8
        )

        assertEquals(1_550L, state.steps)
        assertEquals(8, state.bootCount)
    }

    @Test
    fun sameBootResetAtMidnightStartsNewDayWithoutOldCounterTotal() {
        val previous = StepBaselineCalculator.calculate(
            null,
            100_500L,
            day1,
            bootCount = 7
        )

        val state = StepBaselineCalculator.calculate(
            previous,
            40L,
            day2,
            bootCount = 7
        )

        assertEquals(0L, state.steps)
        assertEquals(40L, state.baseline)
    }

    @Test
    fun midnightRolloverCarriesStepsSinceLastReading() {
        var state = StepBaselineCalculator.calculate(null, 1000L, day1)
        state = StepBaselineCalculator.calculate(state, 1500L, day1)
        assertEquals(500L, state.steps)

        state = StepBaselineCalculator.calculate(state, 1510L, day2)
        assertEquals(day2, state.date)
        assertEquals(10L, state.steps)
        assertEquals(1500L, state.baseline)
    }

    @Test
    fun rolloverAfterOvernightRebootCountsStepsSinceBoot() {
        var state = StepBaselineCalculator.calculate(null, 1000L, day1)
        state = StepBaselineCalculator.calculate(state, 1500L, day1)

        state = StepBaselineCalculator.calculate(state, 200L, day2)
        assertEquals(200L, state.steps)
    }

    @Test
    fun longGapStartsFromZero() {
        var state = StepBaselineCalculator.calculate(null, 1000L, day1)
        state = StepBaselineCalculator.calculate(state, 4000L, day1.plusDays(3))
        assertEquals(0L, state.steps)
    }

    @Test
    fun stepsNeverGoDownInsideOneDay() {
        var state = StepBaselineCalculator.calculate(null, 1000L, day1)
        state = StepBaselineCalculator.calculate(state, 1300L, day1)
        val again = StepBaselineCalculator.calculate(state, 1300L, day1)
        assertEquals(300L, again.steps)
    }
}
