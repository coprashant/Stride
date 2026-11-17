package com.stride.app.core.math

import com.stride.app.domain.model.ActivityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessEstimatorTest {

    @Test
    fun oneHourRunAtTenKmhBurnsMetTimesWeight() {
        val calories = FitnessEstimator.activityCalories(ActivityType.RUN, 10.0, 3_600_000L, 70)
        assertEquals(700, calories)
    }

    @Test
    fun fasterRidesBurnMorePerHour() {
        val slow = FitnessEstimator.activityCalories(ActivityType.RIDE, 14.0, 3_600_000L, 70)
        val fast = FitnessEstimator.activityCalories(ActivityType.RIDE, 28.0, 3_600_000L, 70)
        assertTrue(fast > slow)
    }

    @Test
    fun zeroMovingTimeBurnsNothing() {
        assertEquals(0, FitnessEstimator.activityCalories(ActivityType.WALK, 5.0, 0L, 70))
    }
}
