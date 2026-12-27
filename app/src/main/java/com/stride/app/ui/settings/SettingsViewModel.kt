package com.stride.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.data.backup.BackupManager
import com.stride.app.data.backup.ExportSummary
import com.stride.app.data.backup.ImportSummary
import com.stride.app.data.health.HealthConnectAvailability
import com.stride.app.data.health.HealthConnectController
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater,
    private val backupManager: BackupManager,
    private val healthConnect: HealthConnectController,
    converter: BsDateConverter,
    dateProvider: AdDateProvider
) : ViewModel() {

    // Null until saved values load
    val settings: StateFlow<AppSettings?> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val bsAvailable: Boolean = converter.toBs(dateProvider.today()) != null

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy.asStateFlow()

    private val healthRefresh = MutableStateFlow(0)

    // Null until the first check finishes
    val healthConnectState: StateFlow<HealthConnectUiState?> =
        combine(healthConnect.enabled, healthRefresh) { enabled, _ ->
            val availability = healthConnect.availability()
            HealthConnectUiState(
                enabled = enabled,
                availability = availability,
                hasAccess = availability == HealthConnectAvailability.AVAILABLE &&
                    healthConnect.hasAnyPermission()
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    // Access can change in Health Connect while the screen is away
    fun refreshHealthConnect() {
        healthRefresh.update { it + 1 }
    }

    // Sync starts only when the user allowed at least one kind of data
    fun onHealthPermissionsResult(granted: Set<String>) {
        viewModelScope.launch {
            if (granted.isNotEmpty()) healthConnect.enable()
            refreshHealthConnect()
        }
    }

    fun disableHealthConnect() {
        viewModelScope.launch { healthConnect.disable() }
    }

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
            // Refresh widget after import
            if (result.isSuccess) widgetUpdater.refresh(force = true)
            backupChannel.send(
                result.fold(
                    onSuccess = { BackupEvent.Imported(it) },
                    onFailure = { BackupEvent.ImportFailed }
                )
            )
        }
    }

    private var widgetRefreshJob: Job? = null

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
            scheduleWidgetRefresh()
        }
    }

    // Debounce burst updates
    private fun scheduleWidgetRefresh() {
        widgetRefreshJob?.cancel()
        widgetRefreshJob = viewModelScope.launch {
            delay(WIDGET_REFRESH_DELAY_MILLIS)
            widgetUpdater.refresh(force = true)
        }
    }

    // Flush pending refresh on clear
    override fun onCleared() {
        val hadPendingRefresh = widgetRefreshJob?.isActive == true
        widgetRefreshJob?.cancel()
        if (hadPendingRefresh) {
            CoroutineScope(Dispatchers.Main.immediate).launch {
                widgetUpdater.refresh(force = false)
            }
        }
        super.onCleared()
    }

    // Restart intro with saved profile
    fun replayIntro() {
        update { it.copy(onboardingDone = false) }
    }

    // Reset preferences keeping profile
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

    companion object {
        private const val WIDGET_REFRESH_DELAY_MILLIS = 600L
    }
}

data class HealthConnectUiState(
    val enabled: Boolean,
    val availability: HealthConnectAvailability,
    val hasAccess: Boolean
)

sealed interface BackupEvent {
    data class Exported(val summary: ExportSummary) : BackupEvent
    data object ExportFailed : BackupEvent
    data class Imported(val summary: ImportSummary) : BackupEvent
    data object ImportFailed : BackupEvent
}