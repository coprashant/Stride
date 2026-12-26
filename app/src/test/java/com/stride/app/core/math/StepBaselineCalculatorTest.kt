package com.stride.app.core.math

import com.stride.app.domain.model.StepSensorSource
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun realRebootCountsNewCounterEvenWhenItIsHigherThanOldValue() {
        var state = StepBaselineCalculator.calculate(
            null,
            100L,
            day1,
            bootCount = 7
        )
        state = StepBaselineCalculator.calculate(
            state,
            140L,
            day1,
            bootCount = 7
        )

        state = StepBaselineCalculator.calculate(
            state,
            200L,
            day1,
            bootCount = 8
        )

        assertEquals(240L, state.steps)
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

    @Test
    fun persistentLowerCounterOnSameBootRecoversAfterSecondReading() {
        var state = StepBaselineCalculator.calculate(
            previous = null,
            rawCounter = 1_000L,
            today = day1,
            bootCount = 7
        )
        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 1_200L,
            today = day1,
            bootCount = 7
        )
        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 10L,
            today = day1,
            bootCount = 7
        )
        assertEquals(200L, state.steps)
        assertEquals(10L, state.resetCandidateRaw)

        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 15L,
            today = day1,
            bootCount = 7
        )

        assertEquals(215L, state.steps)
        assertNull(state.resetCandidateRaw)
    }

    @Test
    fun firstReadingAfterBootTodayCountsStepsSinceBoot() {
        val bootedAt = day1.atTime(6, 0).atZone(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

        val state = StepBaselineCalculator.calculate(
            previous = null,
            rawCounter = 850L,
            today = day1,
            bootCount = 9,
            bootedAtMillis = bootedAt
        )

        assertEquals(850L, state.steps)
        assertEquals(0L, state.baseline)
    }

    @Test
    fun incrementalFallbackPreservesCounterTotalWithoutDoubleCountingResume() {
        var state = StepBaselineCalculator.calculate(
            previous = null,
            rawCounter = 10_000L,
            today = day1,
            bootCount = 4
        )
        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 10_120L,
            today = day1,
            bootCount = 4
        )
        state = StepBaselineCalculator.calculateIncremental(
            previous = state,
            incrementalSteps = 3L,
            today = day1,
            nowMillis = 1L,
            sensorSource = StepSensorSource.DETECTOR,
            bootCount = 4
        ).state
        assertEquals(123L, state.steps)

        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 10_123L,
            today = day1,
            bootCount = 4
        )
        assertEquals(123L, state.steps)

        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 10_130L,
            today = day1,
            bootCount = 4
        )
        assertEquals(130L, state.steps)
    }

    @Test
    fun incrementalFallbackStartsNewDayWithOnlyNewEvent() {
        val previous = StepState(
            date = day1,
            baseline = 100L,
            lastRaw = 300L,
            steps = 200L,
            bootCount = 4,
            sensorSource = StepSensorSource.DETECTOR
        )

        val state = StepBaselineCalculator.calculateIncremental(
            previous = previous,
            incrementalSteps = 1L,
            today = day2,
            nowMillis = 1L,
            sensorSource = StepSensorSource.DETECTOR,
            bootCount = 4
        ).state

        assertEquals(day2, state.date)
        assertEquals(1L, state.steps)
    }

    @Test
    fun resumedCounterRecoversStepsMissedByFallback() {
        var state = StepBaselineCalculator.calculate(
            previous = null,
            rawCounter = 10_000L,
            today = day1,
            bootCount = 4
        )
        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 10_120L,
            today = day1,
            bootCount = 4
        )
        state = StepBaselineCalculator.calculateIncremental(
            previous = state,
            incrementalSteps = 7L,
            today = day1,
            nowMillis = 1L,
            sensorSource = StepSensorSource.DETECTOR,
            bootCount = 4
        ).state

        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 10_130L,
            today = day1,
            bootCount = 4
        )

        assertEquals(130L, state.steps)
    }

    @Test
    fun rebootTodayCountsCurrentBootAfterMultiDayGap() {
        val oldState = StepState(
            date = day1.minusDays(3),
            baseline = 1_000L,
            lastRaw = 1_200L,
            steps = 200L,
            bootCount = 4
        )
        val bootedAt = day1.atTime(6, 0).atZone(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

        val state = StepBaselineCalculator.calculate(
            previous = oldState,
            rawCounter = 850L,
            today = day1,
            bootCount = 5,
            bootedAtMillis = bootedAt
        )

        assertEquals(850L, state.steps)
    }

    @Test
    fun fallbackKeepsAllStepsAfterRebootBeforeCounterReturns() {
        var state = StepBaselineCalculator.calculate(
            previous = null,
            rawCounter = 1_000L,
            today = day1,
            bootCount = 4
        )
        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 1_100L,
            today = day1,
            bootCount = 4
        )
        state = StepBaselineCalculator.calculateIncremental(
            previous = state,
            incrementalSteps = 1L,
            today = day1,
            nowMillis = 1L,
            sensorSource = StepSensorSource.DETECTOR,
            bootCount = 5
        ).state
        state = StepBaselineCalculator.calculateIncremental(
            previous = state,
            incrementalSteps = 1L,
            today = day1,
            nowMillis = 2L,
            sensorSource = StepSensorSource.DETECTOR,
            bootCount = 5
        ).state

        assertEquals(102L, state.steps)

        state = StepBaselineCalculator.calculate(
            previous = state,
            rawCounter = 5L,
            today = day1,
            bootCount = 5
        )
        assertEquals(105L, state.steps)
    }
}
