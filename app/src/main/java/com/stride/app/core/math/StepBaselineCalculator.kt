package com.stride.app.core.math

import java.time.LocalDate

// State kept between sensor readings
// steps always equals lastRaw minus baseline
data class StepState(
    val date: LocalDate,
    val baseline: Long,
    val lastRaw: Long,
    val steps: Long
)

// Pure step math with no Android code so it is easy to test
object StepBaselineCalculator {

    fun calculate(previous: StepState?, rawCounter: Long, today: LocalDate): StepState {
        val raw = rawCounter.coerceAtLeast(0L)

        if (previous == null || previous.date != today) {
            return startNewDay(previous, raw, today)
        }

        // Raw value went down so the device rebooted and the counter restarted from zero
        // Keep the steps already counted today and add the new raw value on top
        if (raw < previous.lastRaw) {
            val steps = previous.steps + raw
            return StepState(date = today, baseline = raw - steps, lastRaw = raw, steps = steps)
        }

        // Normal case and steps never go down within one day
        val steps = (raw - previous.baseline).coerceAtLeast(previous.steps)
        return StepState(date = today, baseline = raw - steps, lastRaw = raw, steps = steps)
    }

    private fun startNewDay(previous: StepState?, raw: Long, today: LocalDate): StepState {
        val previousIsYesterday = previous != null && previous.date == today.minusDays(1)

        val baseline = when {
            // First run or a long gap so start from zero
            previous == null || !previousIsYesterday -> raw
            // Steps taken after the last reading belong to the new day
            raw >= previous.lastRaw -> previous.lastRaw
            // Reboot during the night so everything since boot belongs to the new day
            else -> 0L
        }
        return StepState(date = today, baseline = baseline, lastRaw = raw, steps = raw - baseline)
    }
}
