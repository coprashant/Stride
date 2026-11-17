package com.stride.app.domain.logic

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.PersonalRecords

object PersonalRecordsCalculator {
    private const val MIN_RANKED_DISTANCE_METERS = 1_000.0

    fun calculate(activities: List<Activity>, history: List<DailySteps>): PersonalRecords {
        return PersonalRecords(
            longestDistance = activities.maxByOrNull { it.distanceMeters }
                ?.takeIf { it.distanceMeters > 0.0 },
            longestTime = activities.maxByOrNull { it.movingTimeMillis }
                ?.takeIf { it.movingTimeMillis > 0L },
            biggestClimb = activities.maxByOrNull { it.elevationGainMeters }
                ?.takeIf { it.elevationGainMeters >= 1.0 },
            fastestRun = activities
                .filter { it.type == ActivityType.RUN && it.distanceMeters >= MIN_RANKED_DISTANCE_METERS }
                .minByOrNull { it.avgPaceSecPerKm ?: Double.MAX_VALUE },
            fastestRide = activities
                .filter { it.type == ActivityType.RIDE && it.distanceMeters >= MIN_RANKED_DISTANCE_METERS }
                .maxByOrNull { it.avgSpeedMps },
            mostStepsDay = history.maxByOrNull { it.steps }?.takeIf { it.steps > 0 }
        )
    }
}
