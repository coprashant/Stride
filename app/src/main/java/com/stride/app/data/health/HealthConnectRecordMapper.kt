package com.stride.app.data.health

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import com.stride.app.core.health.HealthSyncPlanner
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.RoutePoint
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

data class ActivityWrite(
    val records: List<Record>,
    // Bits of HealthSyncPlanner that tell which optional parts are included
    val parts: Int
)

object HealthConnectRecordMapper {

    fun stepsRecord(
        count: Long,
        window: HealthSyncPlanner.StepWindow,
        zone: ZoneId,
        device: Device
    ): StepsRecord {
        val start = Instant.ofEpochMilli(window.startMillis)
        val end = Instant.ofEpochMilli(window.endMillis)
        return StepsRecord(
            startTime = start,
            startZoneOffset = offsetAt(zone, start),
            endTime = end,
            endZoneOffset = offsetAt(zone, end),
            count = count,
            metadata = Metadata.autoRecorded(
                device = device,
                clientRecordId = window.clientRecordId,
                clientRecordVersion = window.version
            )
        )
    }

    // Returns null when the activity cannot be written, for example when it has no time span
    fun activityWrite(
        activity: ActivityEntity,
        points: List<RoutePoint>,
        granted: Set<String>,
        zone: ZoneId,
        version: Long,
        device: Device,
        includeRoute: Boolean = true
    ): ActivityWrite? {
        val endMillis = activity.endTime ?: return null
        if (endMillis <= activity.startTime || HealthConnectPermissions.exercise !in granted) return null

        val start = Instant.ofEpochMilli(activity.startTime)
        val end = Instant.ofEpochMilli(endMillis)
        val startOffset = offsetAt(zone, start)
        val endOffset = offsetAt(zone, end)
        var parts = 0

        val routePoints = if (includeRoute && HealthConnectPermissions.route in granted) {
            HealthSyncPlanner.routePoints(points, activity.startTime, endMillis)
        } else {
            emptyList()
        }
        val route: ExerciseRoute? = if (routePoints.size >= 2) {
            parts = parts or HealthSyncPlanner.PART_ROUTE
            ExerciseRoute(routePoints.map { it.toLocation() })
        } else {
            null
        }

        val records = mutableListOf<Record>()
        records += ExerciseSessionRecord(
            startTime = start,
            startZoneOffset = startOffset,
            endTime = end,
            endZoneOffset = endOffset,
            metadata = Metadata.activelyRecorded(
                device = device,
                clientRecordId = HealthSyncPlanner.activityClientId(activity.startTime),
                clientRecordVersion = version
            ),
            exerciseType = exerciseType(ActivityType.fromName(activity.type)),
            title = activity.title.trim().take(HealthSyncPlanner.MAX_TITLE_LENGTH).ifBlank { null },
            notes = null,
            segments = emptyList(),
            laps = emptyList(),
            exerciseRoute = route
        )

        if (HealthConnectPermissions.distance in granted &&
            activity.distanceMeters.isFinite() && activity.distanceMeters > 0.0
        ) {
            parts = parts or HealthSyncPlanner.PART_DISTANCE
            records += DistanceRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                distance = Length.meters(activity.distanceMeters),
                metadata = Metadata.activelyRecorded(
                    device = device,
                    clientRecordId = HealthSyncPlanner.distanceClientId(activity.startTime),
                    clientRecordVersion = version
                )
            )
        }

        if (HealthConnectPermissions.calories in granted && activity.caloriesKcal > 0) {
            parts = parts or HealthSyncPlanner.PART_CALORIES
            records += ActiveCaloriesBurnedRecord(
                startTime = start,
                startZoneOffset = startOffset,
                endTime = end,
                endZoneOffset = endOffset,
                energy = Energy.kilocalories(activity.caloriesKcal.toDouble()),
                metadata = Metadata.activelyRecorded(
                    device = device,
                    clientRecordId = HealthSyncPlanner.caloriesClientId(activity.startTime),
                    clientRecordVersion = version
                )
            )
        }
        return ActivityWrite(records, parts)
    }

    fun exerciseType(type: ActivityType): Int = when (type) {
        ActivityType.WALK -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
        ActivityType.RUN -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
        ActivityType.RIDE -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
        ActivityType.HIKE -> ExerciseSessionRecord.EXERCISE_TYPE_HIKING
    }

    private fun RoutePoint.toLocation() = ExerciseRoute.Location(
        time = Instant.ofEpochMilli(timestamp),
        latitude = latitude,
        longitude = longitude,
        altitude = altitude?.takeIf { it.isFinite() }?.let { Length.meters(it) }
    )

    private fun offsetAt(zone: ZoneId, instant: Instant): ZoneOffset = zone.rules.getOffset(instant)
}
