package com.stride.app.ui.activities

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DualDate
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivitiesFilterTest {

    @Test
    fun combinesTitleTypeAndInclusiveDateFilters() {
        val activities = listOf(
            activity(1, "Morning Run", ActivityType.RUN, LocalDate.of(2026, 5, 9)),
            activity(2, "Morning Run", ActivityType.RUN, LocalDate.of(2026, 5, 10)),
            activity(3, "Morning Run", ActivityType.RUN, LocalDate.of(2026, 5, 12)),
            activity(4, "Morning Walk", ActivityType.WALK, LocalDate.of(2026, 5, 10))
        )

        val result = filterAndSortActivities(
            activities = activities,
            type = ActivityType.RUN,
            query = "  morning run ",
            sortOrder = ActivitySortOrder.NEWEST,
            startDate = LocalDate.of(2026, 5, 10),
            endDate = LocalDate.of(2026, 5, 12),
            searchableTitle = Activity::title
        )

        assertEquals(listOf(3L, 2L), result.map { it.id })
    }

    @Test
    fun sortsByDistanceAndElapsedDuration() {
        val activities = listOf(
            activity(1, "A", ActivityType.WALK, LocalDate.of(2026, 5, 1), distance = 500.0, duration = 900_000),
            activity(2, "B", ActivityType.WALK, LocalDate.of(2026, 5, 2), distance = 1_000.0, duration = 600_000),
            activity(3, "C", ActivityType.WALK, LocalDate.of(2026, 5, 3), distance = 750.0, duration = 1_200_000)
        )

        val longestDistance = filterAndSortActivities(
            activities, null, "", ActivitySortOrder.LONGEST_DISTANCE, null, null, Activity::title
        )
        val longestDuration = filterAndSortActivities(
            activities, null, "", ActivitySortOrder.LONGEST_DURATION, null, null, Activity::title
        )

        assertEquals(listOf(2L, 3L, 1L), longestDistance.map { it.id })
        assertEquals(listOf(3L, 1L, 2L), longestDuration.map { it.id })
    }

    private fun activity(
        id: Long,
        title: String,
        type: ActivityType,
        date: LocalDate,
        distance: Double = 1_000.0,
        duration: Long = 600_000
    ): Activity {
        val start = date.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        return Activity(
            id = id,
            type = type,
            title = title,
            startTime = start,
            endTime = start + duration,
            pausedAt = null,
            pausedTotalMillis = 0,
            distanceMeters = distance,
            movingTimeMillis = duration,
            elevationGainMeters = 0.0,
            maxSpeedMps = 0.0,
            caloriesKcal = 0,
            date = DualDate(ad = date, bs = null)
        )
    }
}
