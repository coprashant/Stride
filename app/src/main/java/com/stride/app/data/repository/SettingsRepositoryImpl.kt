package com.stride.app.data.repository

import com.stride.app.core.Constants
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.DashboardMetric
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.model.UserProfile
import com.stride.app.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferences: StridePreferences
) : SettingsRepository {

    override val settings: Flow<AppSettings> = preferences.settings

    override val goal: Flow<Int> = preferences.settings.map { it.goal }.distinctUntilChanged()

    override val profile: Flow<UserProfile> = preferences.settings.map { it.profile }.distinctUntilChanged()

    override val units: Flow<UnitSystem> = preferences.settings.map { it.units }.distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        preferences.updateSettings { current -> sanitize(transform(current)) }
    }

    private fun sanitize(value: AppSettings): AppSettings = value.copy(
        displayName = value.displayName.trim().take(MAX_NAME_LENGTH),
        goal = value.goal.coerceIn(Constants.MIN_GOAL, Constants.MAX_GOAL),
        heightCm = value.heightCm.coerceIn(Constants.MIN_HEIGHT_CM, Constants.MAX_HEIGHT_CM),
        weightKg = value.weightKg.coerceIn(Constants.MIN_WEIGHT_KG, Constants.MAX_WEIGHT_KG),
        dashboardMetricOrder = (value.dashboardMetricOrder + DashboardMetric.entries).distinct(),
        dashboardVisibleMetrics = value.dashboardVisibleMetrics
            .filter { it in DashboardMetric.entries }
            .toSet()
            .ifEmpty { DashboardMetric.entries.toSet() }
    )

    private companion object {
        const val MAX_NAME_LENGTH = 30
    }
}
