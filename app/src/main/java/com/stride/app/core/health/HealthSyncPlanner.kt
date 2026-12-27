package com.stride.app.core.health

import com.stride.app.domain.model.RoutePoint
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min

// Pure rules that decide what is written to Health Connect and under which ids
// Health Connect keeps a record with the same client id only when the new version is higher
// so the ids and versions below make every sync safe to repeat
object HealthSyncPlanner {

    // Days before today that are written on the first sync and on every later sync
    const val SYNC_WINDOW_DAYS = 30L
    const val MAX_ROUTE_POINTS = 2_000
    const val MAX_TITLE_LENGTH = 100
    const val MAX_STEPS_PER_RECORD = 1_000_000L

    // Bits of the optional parts of an activity that Health Connect was allowed to receive
    const val PART_ROUTE = 1
    const val PART_DISTANCE = 2
    const val PART_CALORIES = 4

    data class StepWindow(
        val clientRecordId: String,
        val startMillis: Long,
        val endMillis: Long,
        val version: Long
    )

    fun stepsClientId(date: LocalDate): String = "stride-steps-$date"

    fun activityClientId(startTime: Long): String = "stride-activity-$startTime"

    fun distanceClientId(startTime: Long): String = "${activityClientId(startTime)}-distance"

    fun caloriesClientId(startTime: Long): String = "${activityClientId(startTime)}-calories"

    fun firstSyncedDate(today: LocalDate): LocalDate = today.minusDays(SYNC_WINDOW_DAYS)

    // One record covers a whole day and today ends now because the day is not over yet
    // A finished day gets a higher version than its open version so the end of the record moves to midnight
    fun stepWindow(
        date: LocalDate,
        updatedAt: Long,
        today: LocalDate,
        nowMillis: Long,
        zone: ZoneId
    ): StepWindow? {
        if (date.isAfter(today)) return null
        val finished = date.isBefore(today)
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = if (finished) dayEnd else min(nowMillis, dayEnd)
        if (end <= start) return null
        return StepWindow(stepsClientId(date), start, end, updatedAt * 2 + if (finished) 1 else 0)
    }

    fun stepCount(steps: Int): Long? = steps.toLong().takeIf { it > 0L }?.coerceAtMost(MAX_STEPS_PER_RECORD)

    // Health Connect needs points inside the session, in time order and without a repeated time
    // Long routes are thinned evenly and the first and last point are always kept
    fun routePoints(points: List<RoutePoint>, startMillis: Long, endMillis: Long): List<RoutePoint> {
        var lastTime = Long.MIN_VALUE
        val valid = points
            .sortedBy { it.timestamp }
            .filter { point ->
                val accepted = point.timestamp in startMillis..endMillis &&
                    point.timestamp > lastTime &&
                    point.latitude.isFinite() && point.latitude in -90.0..90.0 &&
                    point.longitude.isFinite() && point.longitude in -180.0..180.0
                if (accepted) lastTime = point.timestamp
                accepted
            }
        if (valid.size < 2) return emptyList()
        if (valid.size <= MAX_ROUTE_POINTS) return valid
        val lastIndex = valid.size - 1L
        return (0 until MAX_ROUTE_POINTS).map { step ->
            valid[(step * lastIndex / (MAX_ROUTE_POINTS - 1)).toInt()]
        }
    }

    fun activityToken(title: String, wantedParts: Int): String = "${title.hashCode()}:$wantedParts"
}

// What has already been written and so does not need to be written again
data class HealthSyncState(
    // AD date to the version of the steps record that was written
    val steps: Map<String, Long> = emptyMap(),
    // Activity start time to a token made from the title and the parts that were allowed
    val activities: Map<Long, String> = emptyMap()
) {
    fun encode(): String {
        val entries = steps.map { (date, version) -> "$STEP_TAG,$date,$version" } +
            activities.map { (start, token) -> "$ACTIVITY_TAG,$start,$token" }
        return entries.joinToString(SEPARATOR)
    }

    companion object {
        private const val STEP_TAG = "s"
        private const val ACTIVITY_TAG = "a"
        private const val SEPARATOR = ";"

        // Damaged entries are skipped so the worst case is that they are written again
        fun decode(raw: String?): HealthSyncState {
            if (raw.isNullOrEmpty()) return HealthSyncState()
            val steps = linkedMapOf<String, Long>()
            val activities = linkedMapOf<Long, String>()
            raw.split(SEPARATOR).forEach { entry ->
                val parts = entry.split(",", limit = 3)
                if (parts.size != 3) return@forEach
                when (parts[0]) {
                    STEP_TAG -> parts[2].toLongOrNull()?.let { steps[parts[1]] = it }
                    ACTIVITY_TAG -> parts[1].toLongOrNull()?.let { activities[it] = parts[2] }
                }
            }
            return HealthSyncState(steps, activities)
        }
    }
}
