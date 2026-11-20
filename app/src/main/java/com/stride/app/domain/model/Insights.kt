package com.stride.app.domain.model

import java.time.LocalDate

// One day of the week strip on the streak card
data class StreakDay(val date: LocalDate, val met: Boolean)

data class StreakInfo(
    val current: Int,
    val best: Int,
    // True when the goal of today is already reached
    val todayDone: Boolean = false,
    // Last seven days ending today
    val week: List<StreakDay> = emptyList()
)

enum class StatsPeriod { WEEK, MONTH, YEAR }

data class PeriodStats(
    val activityCount: Int,
    val distanceMeters: Double,
    val movingTimeMillis: Long,
    val elevationGainMeters: Double,
    val caloriesKcal: Int,
    val steps: Long
)

data class PersonalRecords(
    val longestDistance: Activity?,
    val longestTime: Activity?,
    val biggestClimb: Activity?,
    val fastestRun: Activity?,
    val fastestRide: Activity?,
    val mostStepsDay: DailySteps?
) {
    val isEmpty: Boolean
        get() = longestDistance == null && longestTime == null && biggestClimb == null &&
            fastestRun == null && fastestRide == null && mostStepsDay == null
}

enum class AchievementType(val target: Long) {
    FIRST_GOAL_DAY(1),
    STREAK_7(7),
    STREAK_30(30),
    STEPS_100K(100_000),
    STEPS_1M(1_000_000),
    FIRST_ACTIVITY(1),
    RUN_5K(5_000),
    RUN_10K(10_000),
    DISTANCE_100K(100_000),
    CLIMB_1000M(1_000)
}

data class Achievement(
    val type: AchievementType,
    val current: Long
) {
    val unlocked: Boolean get() = current >= type.target

    val progress: Float get() = (current.toFloat() / type.target).coerceIn(0f, 1f)
}

enum class CalendarMode { BS, AD }

data class CalendarDay(
    val date: LocalDate,
    val day: Int,
    val steps: Int,
    val goal: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class CalendarMonth(
    val mode: CalendarMode,
    val year: Int,
    val month: Int,
    val leadingBlanks: Int,
    val days: List<CalendarDay>,
    val hasPrevious: Boolean,
    val hasNext: Boolean
)
