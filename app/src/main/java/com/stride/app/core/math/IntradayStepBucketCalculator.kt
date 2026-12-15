package com.stride.app.core.math

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min

data class IntradayStepBucketDelta(
    val startHour: Int,
    val steps: Long
)

object IntradayStepBucketCalculator {

    fun forReading(
        previous: StepState?,
        update: StepUpdate,
        today: LocalDate,
        nowMillis: Long,
        zone: ZoneId,
        collectSteps: Boolean = true
    ): List<IntradayStepBucketDelta> {
        val increments = linkedMapOf<Int, IntradayStepBucketDelta>()
        val currentHour = bucketStartHour(Instant.ofEpochMilli(nowMillis).atZone(zone).hour)

        val stepsToAllocate = if (collectSteps) {
            when {
                previous == null || previous.date.isAfter(today) -> 0L
                previous.date == today && update.state.lastRaw < previous.lastRaw ->
                    update.state.lastRaw.coerceAtLeast(0L)
                previous.date == today ->
                    (update.state.steps - previous.steps).coerceAtLeast(0L)
                update.state.date == today ->
                    update.state.steps.coerceAtLeast(0L)
                else -> 0L
            }
        } else {
            0L
        }

        val intervalStart = when {
            previous == null || previous.date.isAfter(today) -> null
            previous.date == today && update.state.lastRaw < previous.lastRaw -> null
            previous.lastRaw > update.state.lastRaw -> null
            previous.lastAt <= 0L -> null
            previous.date == today -> previous.lastAt
            else -> max(previous.lastAt, today.atStartOfDay(zone).toInstant().toEpochMilli())
        }

        if (stepsToAllocate > 0L) {
            allocate(
                steps = stepsToAllocate,
                startMillis = intervalStart,
                endMillis = nowMillis,
                date = today,
                zone = zone,
                fallbackHour = currentHour
            ).forEach { increments[it.startHour] = it }
        }

        increments.putIfAbsent(
            currentHour,
            IntradayStepBucketDelta(currentHour, 0L)
        )
        return increments.values.toList()
    }

    private fun allocate(
        steps: Long,
        startMillis: Long?,
        endMillis: Long,
        date: LocalDate,
        zone: ZoneId,
        fallbackHour: Int
    ): List<IntradayStepBucketDelta> {
        if (startMillis == null || startMillis >= endMillis) {
            return listOf(IntradayStepBucketDelta(fallbackHour, steps))
        }

        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val start = max(startMillis, dayStart)
        val end = min(endMillis, dayEnd)
        if (start >= end) {
            return listOf(IntradayStepBucketDelta(fallbackHour, steps))
        }

        val overlaps = (0..22 step 2).mapNotNull { hour ->
            val bucketStart = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
            val bucketEnd = if (hour == 22) {
                dayEnd
            } else {
                date.atTime(hour + 2, 0).atZone(zone).toInstant().toEpochMilli()
            }
            val overlapStart = max(start, bucketStart)
            val overlap = (min(end, bucketEnd) - overlapStart).coerceAtLeast(0L)
            if (overlap == 0L) null else hour to overlap
        }
        val totalOverlap = overlaps.sumOf { it.second }
        if (totalOverlap == 0L) {
            return listOf(IntradayStepBucketDelta(fallbackHour, steps))
        }

        var remaining = steps
        return overlaps.mapIndexedNotNull { index, (hour, overlap) ->
            val share = if (index == overlaps.lastIndex) {
                remaining
            } else {
                (
                    steps / totalOverlap * overlap +
                        steps % totalOverlap * overlap / totalOverlap
                    ).coerceAtMost(remaining)
            }
            remaining -= share
            if (share == 0L) null else IntradayStepBucketDelta(hour, share)
        }
    }

    private fun bucketStartHour(hour: Int): Int = hour / 2 * 2
}
