package com.stride.app.domain.logic

import com.stride.app.domain.model.Achievement
import com.stride.app.domain.model.AchievementType
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.StreakInfo

object AchievementEvaluator {

    fun evaluate(
        history: List<DailySteps>,
        activities: List<Activity>,
        streak: StreakInfo
    ): List<Achievement> {
        val goalDays = history.count { it.goal > 0 && it.steps >= it.goal }.toLong()
        val totalSteps = history.sumOf { it.steps.toLong() }
        val longestRun = activities
            .filter { it.type == ActivityType.RUN }
            .maxOfOrNull { it.distanceMeters } ?: 0.0
        val totalDistance = activities.sumOf { it.distanceMeters }
        val totalClimb = activities.sumOf { it.elevationGainMeters }

        return AchievementType.entries.map { type ->
            val current = when (type) {
                AchievementType.FIRST_GOAL_DAY -> goalDays
                AchievementType.STREAK_7, AchievementType.STREAK_30 -> streak.best.toLong()
                AchievementType.STEPS_100K, AchievementType.STEPS_1M -> totalSteps
                AchievementType.FIRST_ACTIVITY -> activities.size.toLong()
                AchievementType.RUN_5K, AchievementType.RUN_10K -> longestRun.toLong()
                AchievementType.DISTANCE_100K -> totalDistance.toLong()
                AchievementType.CLIMB_1000M -> totalClimb.toLong()
            }
            Achievement(type = type, current = current)
        }
    }
}
