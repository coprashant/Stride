package com.stride.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater,
    converter: BsDateConverter,
    dateProvider: AdDateProvider
) : ViewModel() {

    // Null until the saved values are read so fields never start from fake defaults
    val settings: StateFlow<AppSettings?> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val bsAvailable: Boolean = converter.toBs(dateProvider.today()) != null

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
            widgetUpdater.refresh(force = true)
        }
    }

    // Shows the welcome flow again and the saved profile is used as the start values
    fun replayIntro() {
        update { it.copy(onboardingDone = false) }
    }

    // Appearance and calendar and recording options go back to defaults while the profile is kept
    fun resetPreferences() {
        update { current ->
            AppSettings(
                displayName = current.displayName,
                goal = current.goal,
                heightCm = current.heightCm,
                weightKg = current.weightKg,
                units = current.units
            )
        }
    }
}
