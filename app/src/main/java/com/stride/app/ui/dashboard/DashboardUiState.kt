package com.stride.app.ui.dashboard

import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.IntradayStepBucket
import com.stride.app.domain.model.StreakInfo
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.model.UserProfile

data class DashboardUiState(
    val isLoading: Boolean = true,
    val sensorAvailable: Boolean = true,
    val today: DailySteps? = null,
    val intradayBuckets: List<IntradayStepBucket> = emptyList(),
    val weekly: List<DailySteps> = emptyList(),
    val profile: UserProfile = UserProfile(),
    val units: UnitSystem = UnitSystem.METRIC,
    val streak: StreakInfo = StreakInfo(0, 0),
    val distanceMeters: Double = 0.0,
    val calories: Int = 0
)
