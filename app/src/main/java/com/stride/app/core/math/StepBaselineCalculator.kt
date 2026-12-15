package com.stride.app.core.math

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

// State kept between sensor readings
// steps always equals lastRaw minus baseline
// lastAt is the wall clock time of the last reading and zero when unknown
data class StepState(
    val date: LocalDate,
    val baseline: Long,
    val lastRaw: Long,
    val steps: Long,
    val lastAt: Long = 0L
)

// closed lists finished days that gained steps because of a late reading
data class StepUpdate(
    val state: StepState,
    val closed: List<Pair<LocalDate, Long>> = emptyList()
)

// Pure step math with no Android code so it is easy to test
object StepBaselineCalculator {

    private const val MAX_SPREAD_DAYS = 31L

    fun calculate(
        previous: StepState?,
        rawCounter: Long,
        today: LocalDate,
        nowMillis: Long = 0L,
        zone: ZoneId = ZoneOffset.UTC,
        seedSteps: Long = 0L
    ): StepState = calculateWithCarry(previous, rawCounter, today, nowMillis, zone, seedSteps).state

    // seedSteps is the count already saved for today and it is used when the state was lost
    fun calculateWithCarry(
        previous: StepState?,
        rawCounter: Long,
        today: LocalDate,
        nowMillis: Long = 0L,
        zone: ZoneId = ZoneOffset.UTC,
        seedSteps: Long = 0L
    ): StepUpdate {
        val raw = rawCounter.coerceAtLeast(0L)

        if (previous == null || previous.date != today) {
            return startNewDay(previous, raw, today, nowMillis, zone, seedSteps)
        }

        // Raw value went down so the device rebooted and the counter restarted from zero
        // Keep the steps already counted today and add the new raw value on top
        if (raw < previous.lastRaw) {
            val steps = previous.steps + raw
            return StepUpdate(StepState(today, raw - steps, raw, steps, nowMillis))
        }

        // Normal case and steps never go down within one day
        val steps = (raw - previous.baseline).coerceAtLeast(previous.steps)
        return StepUpdate(StepState(today, raw - steps, raw, steps, nowMillis))
    }

    private fun startNewDay(
        previous: StepState?,
        raw: Long,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
        seed: Long
    ): StepUpdate {
        // State lost or from a later date so continue from the saved count of today
        if ((previous == null || previous.date.isAfter(today)) && seed > 0L) {
            return StepUpdate(StepState(today, raw - seed, raw, seed, now))
        }

        // Late reading so share the new steps over the days since the last reading
        if (previous != null && previous.date.isBefore(today) && raw >= previous.lastRaw) {
            spread(previous, raw, today, now, zone)?.let { return it }
        }

        val previousIsYesterday = previous != null && previous.date == today.minusDays(1)

        val baseline = when {
            // First run or a long gap so start from zero
            previous == null || !previousIsYesterday -> raw
            // Steps taken after the last reading belong to the new day
            raw >= previous.lastRaw -> previous.lastRaw
            // Reboot during the night so everything since boot belongs to the new day
            else -> 0L
        }
        return StepUpdate(StepState(today, baseline, raw, raw - baseline, now))
    }

    // Steps are split by how much of the quiet time each day covers
    // A reading taken right at midnight puts everything on the old day
    private fun spread(
        previous: StepState,
        raw: Long,
        today: LocalDate,
        now: Long,
        zone: ZoneId
    ): StepUpdate? {
        val last = previous.lastAt
        val total = now - last
        val days = ChronoUnit.DAYS.between(previous.date, today)
        if (last <= 0L || now <= 0L || total <= 0L || days > MAX_SPREAD_DAYS) return null

        val delta = raw - previous.lastRaw
        val closed = ArrayList<Pair<LocalDate, Long>>()
        var given = 0L
        var date = previous.date
        while (date.isBefore(today)) {
            val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val overlap = (minOf(now, end) - maxOf(last, start)).coerceAtLeast(0L)
            val share = delta * overlap / total
            given += share
            val base = if (date == previous.date) previous.steps else 0L
            if (date == previous.date || share > 0L) closed += date to (base + share)
            date = date.plusDays(1)
        }
        val todaySteps = delta - given
        return StepUpdate(StepState(today, raw - todaySteps, raw, todaySteps, now), closed)
    }
}
