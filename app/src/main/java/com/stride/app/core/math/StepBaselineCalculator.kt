package com.stride.app.core.math

import com.stride.app.domain.model.StepSensorSource
import java.time.Instant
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
    val lastAt: Long = 0L,
    val bootCount: Int = UNKNOWN_BOOT_COUNT,
    val sensorSource: StepSensorSource = StepSensorSource.COUNTER,
    val resetCandidateRaw: Long? = null,
    val lastCounterRaw: Long? = null,
    val lastCounterBootCount: Int = UNKNOWN_BOOT_COUNT,
    val fallbackStepsSinceCounter: Long = 0L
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
        seedSteps: Long = 0L,
        bootCount: Int = UNKNOWN_BOOT_COUNT,
        bootedAtMillis: Long = 0L
    ): StepState = calculateWithCarry(
        previous,
        rawCounter,
        today,
        nowMillis,
        zone,
        seedSteps,
        bootCount,
        bootedAtMillis
    ).state

    // seedSteps is the count already saved for today and it is used when the state was lost
    fun calculateWithCarry(
        previous: StepState?,
        rawCounter: Long,
        today: LocalDate,
        nowMillis: Long = 0L,
        zone: ZoneId = ZoneOffset.UTC,
        seedSteps: Long = 0L,
        bootCount: Int = UNKNOWN_BOOT_COUNT,
        bootedAtMillis: Long = 0L,
        sensorSource: StepSensorSource = StepSensorSource.COUNTER
    ): StepUpdate {
        val raw = rawCounter.coerceAtLeast(0L)
        val knownCurrentBoot = bootCount >= 0
        val knownPreviousBoot = previous?.bootCount?.let { it >= 0 } == true
        val counterMayHaveRebooted = !knownCurrentBoot ||
            !knownPreviousBoot ||
            previous?.bootCount != bootCount
        val confirmedBootChange = knownCurrentBoot &&
            knownPreviousBoot &&
            previous?.bootCount != bootCount

        if (previous != null && previous.sensorSource != sensorSource) {
            val steps = if (previous.date == today) {
                val counterBootChanged = previous.lastCounterBootCount >= 0 &&
                    knownCurrentBoot &&
                    previous.lastCounterBootCount != bootCount
                val counterDelta = previous.lastCounterRaw?.let { lastCounter ->
                    when {
                        counterBootChanged -> raw
                        raw < lastCounter -> raw
                        else -> raw - lastCounter
                    }
                } ?: if (
                    previous.lastCounterBootCount >= 0 &&
                    previous.lastCounterBootCount == bootCount
                ) {
                    raw
                } else {
                    0L
                }
                previous.steps +
                    (counterDelta - previous.fallbackStepsSinceCounter).coerceAtLeast(0L)
            } else {
                seedSteps
            }
            return StepUpdate(
                StepState(
                    date = today,
                    baseline = raw - steps,
                    lastRaw = raw,
                    steps = steps,
                    lastAt = nowMillis,
                    bootCount = bootCount,
                    sensorSource = sensorSource
                )
            )
        }

        if (previous == null || previous.date != today) {
            return startNewDay(
                previous,
                raw,
                today,
                nowMillis,
                zone,
                seedSteps,
                bootCount,
                counterMayHaveRebooted,
                confirmedBootChange,
                bootedAtMillis
            )
        }

        if (confirmedBootChange) {
            val steps = previous.steps + raw
            return StepUpdate(
                StepState(
                    today,
                    raw - steps,
                    raw,
                    steps,
                    nowMillis,
                    bootCount,
                    sensorSource
                )
            )
        }

        // A lower counter is only a reboot when Android reports a different boot.
        // Some sensor hubs emit one stale or reset value without a device reboot.
        if (raw < previous.lastRaw) {
            if (!counterMayHaveRebooted) {
                val candidate = previous.resetCandidateRaw
                if (candidate != null && raw > candidate) {
                    val steps = previous.steps + raw
                    return StepUpdate(
                        StepState(
                            date = today,
                            baseline = raw - steps,
                            lastRaw = raw,
                            steps = steps,
                            lastAt = nowMillis,
                            bootCount = bootCount,
                            sensorSource = sensorSource
                        )
                    )
                }
                return StepUpdate(
                    previous.copy(
                        lastAt = nowMillis,
                        bootCount = bootCount,
                        resetCandidateRaw = minOf(raw, candidate ?: raw)
                    )
                )
            }
            val steps = previous.steps + raw
            return StepUpdate(
                StepState(
                    today,
                    raw - steps,
                    raw,
                    steps,
                    nowMillis,
                    bootCount,
                    sensorSource
                )
            )
        }

        // Normal case and steps never go down within one day
        val steps = (raw - previous.baseline).coerceAtLeast(previous.steps)
        return StepUpdate(
            StepState(
                today,
                raw - steps,
                raw,
                steps,
                nowMillis,
                bootCount,
                sensorSource
            )
        )
    }

    fun calculateIncremental(
        previous: StepState?,
        incrementalSteps: Long,
        today: LocalDate,
        nowMillis: Long,
        sensorSource: StepSensorSource,
        seedSteps: Long = 0L,
        bootCount: Int = UNKNOWN_BOOT_COUNT
    ): StepUpdate {
        val increment = incrementalSteps.coerceAtLeast(0L)
        val current = if (previous?.date == today) previous else null
        val steps = (current?.steps ?: seedSteps) + increment
        val raw = current?.lastRaw ?: 0L
        val lastCounterRawBeforeReboot = current?.lastCounterRaw
            ?: if (current?.sensorSource == StepSensorSource.COUNTER) current.lastRaw else null
        val lastCounterBootCountBeforeReboot = if (
            current?.lastCounterBootCount?.let { it >= 0 } == true
        ) {
            current.lastCounterBootCount
        } else if (current?.sensorSource == StepSensorSource.COUNTER) {
            current.bootCount
        } else {
            UNKNOWN_BOOT_COUNT
        }
        val counterBootChanged = lastCounterBootCountBeforeReboot >= 0 &&
            bootCount >= 0 &&
            lastCounterBootCountBeforeReboot != bootCount
        val lastCounterRaw = if (counterBootChanged) null else lastCounterRawBeforeReboot
        val lastCounterBootCount = if (counterBootChanged) {
            bootCount
        } else {
            lastCounterBootCountBeforeReboot
        }
        val fallbackSteps = (
            if (counterBootChanged) 0L else current?.fallbackStepsSinceCounter ?: 0L
            ) + increment
        return StepUpdate(
            StepState(
                date = today,
                baseline = raw - steps,
                lastRaw = raw,
                steps = steps,
                lastAt = nowMillis,
                bootCount = bootCount,
                sensorSource = sensorSource,
                lastCounterRaw = lastCounterRaw,
                lastCounterBootCount = lastCounterBootCount,
                fallbackStepsSinceCounter = fallbackSteps
            )
        )
    }

    private fun startNewDay(
        previous: StepState?,
        raw: Long,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
        seed: Long,
        bootCount: Int,
        counterMayHaveRebooted: Boolean,
        confirmedBootChange: Boolean,
        bootedAtMillis: Long
    ): StepUpdate {
        // State lost or from a later date so continue from the saved count of today
        if ((previous == null || previous.date.isAfter(today)) && seed > 0L) {
            return StepUpdate(StepState(today, raw - seed, raw, seed, now, bootCount))
        }

        // Late reading so share the new steps over the days since the last reading
        if (
            previous != null &&
            previous.date.isBefore(today) &&
            raw >= previous.lastRaw &&
            !confirmedBootChange
        ) {
            spread(previous, raw, today, now, zone, bootCount)?.let { return it }
        }

        val previousIsYesterday = previous != null && previous.date == today.minusDays(1)

        val baseline = when {
            previous == null && bootedOn(today, bootedAtMillis, zone) -> 0L
            confirmedBootChange && bootedOn(today, bootedAtMillis, zone) -> 0L
            // First run or a long gap so start from zero
            previous == null || !previousIsYesterday -> raw
            // Steps taken after the last reading belong to the new day
            raw >= previous.lastRaw && !confirmedBootChange -> previous.lastRaw
            confirmedBootChange && !bootedOn(today, bootedAtMillis, zone) -> raw
            // A real overnight reboot means everything since boot belongs to the new day
            counterMayHaveRebooted -> 0L
            // A reset or stale event on the same boot starts the new day from that value
            else -> raw
        }
        return StepUpdate(
            StepState(
                today,
                baseline,
                raw,
                raw - baseline,
                now,
                bootCount,
                StepSensorSource.COUNTER
            )
        )
    }

    // Steps are split by how much of the quiet time each day covers
    // A reading taken right at midnight puts everything on the old day
    private fun spread(
        previous: StepState,
        raw: Long,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
        bootCount: Int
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
        return StepUpdate(
            StepState(
                today,
                raw - todaySteps,
                raw,
                todaySteps,
                now,
                bootCount,
                StepSensorSource.COUNTER
            ),
            closed
        )
    }

    private fun bootedOn(today: LocalDate, bootedAtMillis: Long, zone: ZoneId): Boolean =
        bootedAtMillis > 0L &&
            Instant.ofEpochMilli(bootedAtMillis).atZone(zone).toLocalDate() == today
}

const val UNKNOWN_BOOT_COUNT = -1
