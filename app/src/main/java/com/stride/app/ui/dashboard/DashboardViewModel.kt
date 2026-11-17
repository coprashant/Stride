package com.stride.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.data.sensor.StepSensorDataSource
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.usecase.ObserveStreakUseCase
import com.stride.app.domain.usecase.ObserveTodayStepsUseCase
import com.stride.app.domain.usecase.ObserveWeeklyStepsUseCase
import com.stride.app.service.ServiceLauncher
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeTodaySteps: ObserveTodayStepsUseCase,
    observeWeeklySteps: ObserveWeeklyStepsUseCase,
    observeStreak: ObserveStreakUseCase,
    private val settingsRepository: SettingsRepository,
    private val stepSensorDataSource: StepSensorDataSource,
    private val serviceLauncher: ServiceLauncher
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        observeTodaySteps(),
        observeWeeklySteps(),
        settingsRepository.profile,
        settingsRepository.units,
        observeStreak()
    ) { today, weekly, profile, units, streak ->
        DashboardUiState(
            isLoading = false,
            sensorAvailable = stepSensorDataSource.isAvailable,
            today = today,
            weekly = weekly,
            profile = profile,
            units = units,
            streak = streak,
            distanceMeters = FitnessEstimator.distanceMeters(today.steps, profile),
            calories = FitnessEstimator.calories(today.steps, profile)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(sensorAvailable = stepSensorDataSource.isAvailable)
    )

    // Returns false when permission is missing or the system blocked the start
    fun startTracking(): Boolean = serviceLauncher.startStepTracking()
}
