package com.stride.app.domain

import com.stride.app.domain.logic.AchievementEvaluator
import com.stride.app.domain.model.Achievement
import com.stride.app.domain.model.AchievementType
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.DualDate
import com.stride.app.domain.model.StreakInfo
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEvaluatorTest {

    private fun run(meters: Double) = Activity(
        id = 1, type = ActivityType.RUN, title = "", startTime = 0L, endTime = 1L,
        pausedAt = null, pausedTotalMillis = 0L, distanceMeters = meters, movingTimeMillis = 1L,
        elevationGainMeters = 0.0, maxSpeedMps = 0.0, caloriesKcal = 0,
        date = DualDate(LocalDate.of(2026, 1, 1), null)
    )

    private fun find(list: List<Achievement>, type: AchievementType) = list.first { it.type == type }

    @Test
    fun tenKilometerRunUnlocksBothRunBadges() {
        val result = AchievementEvaluator.evaluate(emptyList(), listOf(run(10_500.0)), StreakInfo(0, 0))
        assertTrue(find(result, AchievementType.RUN_5K).unlocked)
        assertTrue(find(result, AchievementType.RUN_10K).unlocked)
        assertTrue(find(result, AchievementType.FIRST_ACTIVITY).unlocked)
    }

    @Test
    fun partialProgressIsReportedAsFraction() {
        val history = listOf(DailySteps(DualDate(LocalDate.of(2026, 1, 1), null), 50_000, 10_000))
        val result = AchievementEvaluator.evaluate(history, emptyList(), StreakInfo(3, 3))
        val steps = find(result, AchievementType.STEPS_100K)
        assertFalse(steps.unlocked)
        assertEquals(0.5f, steps.progress, 0.001f)
        assertEquals(3L, find(result, AchievementType.STREAK_7).current)
    }
}
