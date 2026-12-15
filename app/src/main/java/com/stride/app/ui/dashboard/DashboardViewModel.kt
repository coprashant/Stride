package com.stride.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.Constants
import com.stride.app.core.battery.BatteryHelper
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.data.sensor.StepSensorDataSource
import com.stride.app.domain.model.ServiceHealth
import com.stride.app.domain.model.StreakInfo
import com.stride.app.domain.model.TodayMetricsDefaultView
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.usecase.ObserveStreakUseCase
import com.stride.app.domain.usecase.ObserveTodayIntradayStepsUseCase
import com.stride.app.domain.usecase.ObserveTodayStepsUseCase
import com.stride.app.domain.usecase.ObserveWeeklyStepsUseCase
import com.stride.app.service.ServiceLauncher
import com.stride.app.ui.keeprunning.NudgeKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeTodaySteps: ObserveTodayStepsUseCase,
    observeTodayIntradaySteps: ObserveTodayIntradayStepsUseCase,
    observeWeeklySteps: ObserveWeeklyStepsUseCase,
    observeStreak: ObserveStreakUseCase,
    private val settingsRepository: SettingsRepository,
    private val stepSensorDataSource: StepSensorDataSource,
    private val serviceLauncher: ServiceLauncher,
    private val preferences: StridePreferences,
    private val batteryHelper: BatteryHelper
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(observeTodaySteps(), observeTodayIntradaySteps()) { today, buckets ->
            today to buckets
        },
        observeWeeklySteps(),
        settingsRepository.profile,
        settingsRepository.units,
        observeStreak()
    ) { todayAndBuckets, weekly, profile, units, streak ->
        val (today, intradayBuckets) = todayAndBuckets
        DashboardUiState(
            isLoading = false,
            sensorAvailable = stepSensorDataSource.isAvailable,
            today = today,
            intradayBuckets = intradayBuckets,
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

    // Bumped on resume because battery state can change outside the app
    private val nudgeTick = MutableStateFlow(0)

    val nudge: StateFlow<NudgeKind> = combine(preferences.serviceHealth, nudgeTick) { health, _ ->
        computeNudge(health)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NudgeKind.NONE
    )

    fun refreshNudge() = nudgeTick.update { it + 1 }

    fun updateTodayMetricsDefaultView(view: TodayMetricsDefaultView) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(todayMetricsDefaultView = view) }
        }
    }

    // Day that was closed in this session so the dialog hides before the save finishes
    private val dismissedDay = MutableStateFlow<String?>(null)

    // Streak to celebrate once on the day its goal is reached and null otherwise
    val celebration: StateFlow<StreakInfo?> = combine(
        uiState.map { it.streak }.distinctUntilChanged(),
        preferences.streakCelebratedDate,
        dismissedDay
    ) { streak, saved, dismissed ->
        val day = streak.celebrationDay()
        streak.takeIf { day != null && day != saved && day != dismissed }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    fun onStreakCelebrated() {
        val day = uiState.value.streak.celebrationDay() ?: return
        dismissedDay.value = day
        viewModelScope.launch { preferences.setStreakCelebratedDate(day) }
    }

    private fun StreakInfo.celebrationDay(): String? =
        if (todayDone && current > 0) week.lastOrNull()?.date?.toString() else null

    fun snoozeNudge(kind: NudgeKind) {
        val length = if (kind == NudgeKind.URGENT) {
            Constants.NUDGE_SNOOZE_URGENT_MILLIS
        } else {
            Constants.NUDGE_SNOOZE_SUGGEST_MILLIS
        }
        viewModelScope.launch { preferences.snoozeNudge(System.currentTimeMillis() + length) }
    }

    fun hideNudge() {
        viewModelScope.launch { preferences.hideNudge() }
    }

    // Repeated silent stops are urgent and a strict phone brand gets a gentle hint after a day
    private fun computeNudge(health: ServiceHealth): NudgeKind {
        val now = System.currentTimeMillis()
        if (now < health.snoozeUntil) return NudgeKind.NONE
        if (health.recentKills(now, Constants.KILL_WINDOW_MILLIS) >= Constants.NUDGE_KILLS_THRESHOLD) {
            return NudgeKind.URGENT
        }
        val suggest = !health.hidden &&
            batteryHelper.oem().aggressive &&
            !batteryHelper.isExempt() &&
            batteryHelper.daysSinceInstall(now) >= Constants.NUDGE_MIN_INSTALL_DAYS
        return if (suggest) NudgeKind.SUGGEST else NudgeKind.NONE
    }

    // Returns false when permission is missing or the system blocked the start
    fun startTracking(): Boolean = serviceLauncher.startStepTracking()
}
