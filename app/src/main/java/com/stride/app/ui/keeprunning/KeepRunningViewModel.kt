package com.stride.app.ui.keeprunning

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.Constants
import com.stride.app.core.battery.BatteryHelper
import com.stride.app.core.oem.Oem
import com.stride.app.core.permission.PermissionUtils
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.data.sensor.StepSensorDataSource
import com.stride.app.service.ServiceLauncher
import com.stride.app.service.StepTrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KeepRunningState(
    val oem: Oem = Oem.OTHER,
    val deviceName: String = "",
    val sensorAvailable: Boolean = true,
    val serviceRunning: Boolean = false,
    val activityGranted: Boolean = true,
    val notificationsOn: Boolean = true,
    val batteryExempt: Boolean = false,
    val recentKills: Int = 0
)

@HiltViewModel
class KeepRunningViewModel @Inject constructor(
    private val batteryHelper: BatteryHelper,
    private val serviceLauncher: ServiceLauncher,
    private val preferences: StridePreferences,
    private val sensor: StepSensorDataSource,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    // Bumped on resume so the checks are read again after the person returns from a system screen
    private val tick = MutableStateFlow(0)

    val state: StateFlow<KeepRunningState> = combine(preferences.serviceHealth, tick) { health, _ ->
        KeepRunningState(
            oem = batteryHelper.oem(),
            deviceName = batteryHelper.deviceName(),
            sensorAvailable = sensor.isAvailable,
            serviceRunning = StepTrackingService.isRunning,
            activityGranted = PermissionUtils.hasActivityRecognition(appContext),
            notificationsOn = batteryHelper.notificationsEnabled(),
            batteryExempt = batteryHelper.isExempt(),
            recentKills = health.recentKills(System.currentTimeMillis(), Constants.KILL_WINDOW_MILLIS)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KeepRunningState(oem = batteryHelper.oem(), deviceName = batteryHelper.deviceName())
    )

    fun refresh() = tick.update { it + 1 }

    fun restartService() {
        serviceLauncher.startStepTracking()
        viewModelScope.launch {
            delay(RESTART_CHECK_DELAY)
            refresh()
        }
    }

    fun requestExemption(context: Context) {
        batteryHelper.requestExemption(context)
    }

    fun openBattery(context: Context, oem: Oem) {
        batteryHelper.openBatterySettings(context, oem)
    }

    fun hasAutostart(oem: Oem): Boolean = batteryHelper.hasAutostartScreen(oem)

    fun openAutostart(context: Context, oem: Oem) {
        batteryHelper.openAutostart(context, oem)
    }

    fun openAppInfo(context: Context) {
        batteryHelper.openAppInfo(context)
    }

    // The person says the phone is set up so reminders stop until new stops are seen
    fun markDone() {
        viewModelScope.launch { preferences.resetServiceHealth() }
    }

    private companion object {
        const val RESTART_CHECK_DELAY = 900L
    }
}
