package com.stride.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.date.AdDateProvider
import android.net.Uri
import com.stride.app.core.date.BsDateConverter
import com.stride.app.data.backup.BackupManager
import com.stride.app.data.backup.ExportSummary
import com.stride.app.data.backup.ImportSummary
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater,
    private val backupManager: BackupManager,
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

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy.asStateFlow()

    private val backupChannel = Channel<BackupEvent>(Channel.BUFFERED)
    val backupEvents: Flow<BackupEvent> = backupChannel.receiveAsFlow()

    fun exportTo(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            val result = backupManager.export(uri)
            _backupBusy.value = false
            backupChannel.send(
                result.fold(
                    onSuccess = { BackupEvent.Exported(it) },
                    onFailure = { BackupEvent.ExportFailed }
                )
            )
        }
    }

    fun importFrom(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            val result = backupManager.import(uri)
            _backupBusy.value = false
            // Steps and records changed so the widget is redrawn
            if (result.isSuccess) widgetUpdater.refresh(force = true)
            backupChannel.send(
                result.fold(
                    onSuccess = { BackupEvent.Imported(it) },
                    onFailure = { BackupEvent.ImportFailed }
                )
            )
        }
    }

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

sealed interface BackupEvent {
    data class Exported(val summary: ExportSummary) : BackupEvent
    data object ExportFailed : BackupEvent
    data class Imported(val summary: ImportSummary) : BackupEvent
    data object ImportFailed : BackupEvent
}
