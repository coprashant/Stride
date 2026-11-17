package com.stride.app.domain.repository

import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    val goal: Flow<Int>
    val profile: Flow<UserProfile>
    val units: Flow<UnitSystem>

    // Values are clamped to safe ranges before they are saved
    suspend fun update(transform: (AppSettings) -> AppSettings)
}
