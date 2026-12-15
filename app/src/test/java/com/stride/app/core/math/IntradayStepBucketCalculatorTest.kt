package com.stride.app.core.math

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class IntradayStepBucketCalculatorTest {

    private val date = LocalDate.of(2026, 12, 15)
    private val zone = ZoneOffset.UTC

    @Test
    fun splitsStepsAcrossTwoHourIntervals() {
        val start = date.atTime(0, 0).toInstant(zone).toEpochMilli()
        val end = date.atTime(3, 0).toInstant(zone).toEpochMilli()
        val previous = StepState(date, baseline = 100L, lastRaw = 100L, steps = 0L, lastAt = start)
        val update = StepUpdate(
            StepState(date, baseline = 100L, lastRaw = 220L, steps = 120L, lastAt = end)
        )

        val buckets = IntradayStepBucketCalculator.forReading(previous, update, date, end, zone)

        assertEquals(mapOf(0 to 80L, 2 to 40L), buckets.associate { it.startHour to it.steps })
    }

    @Test
    fun resetAssignsPostRebootStepsToCurrentBucket() {
        val lastAt = date.atTime(8, 30).toInstant(zone).toEpochMilli()
        val now = date.atTime(9, 15).toInstant(zone).toEpochMilli()
        val previous = StepState(date, baseline = 400L, lastRaw = 500L, steps = 100L, lastAt = lastAt)
        val update = StepUpdate(
            StepState(date, baseline = -100L, lastRaw = 30L, steps = 130L, lastAt = now)
        )

        val buckets = IntradayStepBucketCalculator.forReading(previous, update, date, now, zone)

        assertEquals(30L, buckets.single { it.startHour == 8 }.steps)
    }

    @Test
    fun firstCollectionReadingOnlyCreatesCurrentBucket() {
        val start = date.atTime(8, 0).toInstant(zone).toEpochMilli()
        val now = date.atTime(9, 15).toInstant(zone).toEpochMilli()
        val previous = StepState(date, baseline = 400L, lastRaw = 500L, steps = 100L, lastAt = start)
        val update = StepUpdate(
            StepState(date, baseline = 400L, lastRaw = 530L, steps = 130L, lastAt = now)
        )

        val buckets = IntradayStepBucketCalculator.forReading(
            previous = previous,
            update = update,
            today = date,
            nowMillis = now,
            zone = zone,
            collectSteps = false
        )

        assertEquals(0L, buckets.sumOf { it.steps })
        assertEquals(8, buckets.single().startHour)
    }

    @Test
    fun midnightRolloverAllocatesOnlyCurrentDaysShareToItsBuckets() {
        val yesterday = date.minusDays(1)
        val lastAt = yesterday.atTime(23, 0).toInstant(zone).toEpochMilli()
        val now = date.atTime(3, 0).toInstant(zone).toEpochMilli()
        val previous = StepState(yesterday, baseline = 1_000L, lastRaw = 1_000L, steps = 0L, lastAt = lastAt)
        val update = StepBaselineCalculator.calculateWithCarry(
            previous = previous,
            rawCounter = 1_080L,
            today = date,
            nowMillis = now,
            zone = zone
        )

        val buckets = IntradayStepBucketCalculator.forReading(previous, update, date, now, zone)

        assertEquals(update.state.steps, buckets.sumOf { it.steps })
        assertEquals(mapOf(0 to 40L, 2 to 20L), buckets.associate { it.startHour to it.steps })
    }

    @Test
    fun rolloverAtMidnightDoesNotPutYesterdayStepsIntoToday() {
        val yesterday = date.minusDays(1)
        val lastAt = yesterday.atTime(23, 0).toInstant(zone).toEpochMilli()
        val now = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val previous = StepState(yesterday, baseline = 1_000L, lastRaw = 1_000L, steps = 0L, lastAt = lastAt)
        val update = StepBaselineCalculator.calculateWithCarry(
            previous = previous,
            rawCounter = 1_030L,
            today = date,
            nowMillis = now,
            zone = zone
        )

        val buckets = IntradayStepBucketCalculator.forReading(previous, update, date, now, zone)

        assertEquals(0L, buckets.sumOf { it.steps })
        assertEquals(0, buckets.single().startHour)
    }
}
