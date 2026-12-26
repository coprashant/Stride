package com.stride.app.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.stride.app.core.permission.PermissionUtils
import com.stride.app.data.sensor.StepSensorDataSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceLauncher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sensorDataSource: StepSensorDataSource
) {

    // Returns false when permission is missing or the system blocks the start
    @Synchronized
    fun startStepTracking(): Boolean {
        if (
            !sensorDataSource.isAvailable ||
            !PermissionUtils.hasActivityRecognition(context)
        ) {
            return false
        }
        if (StepTrackingService.isRunningOrStarting) return true
        StepTrackingService.markStartRequested()
        return start(Intent(context, StepTrackingService::class.java)).also { started ->
            if (!started) StepTrackingService.markStartFailed()
        }
    }

    fun startRouteTracking(): Boolean {
        if (!PermissionUtils.hasLocation(context)) return false
        return start(Intent(context, RouteTrackingService::class.java))
    }

    private fun start(intent: Intent): Boolean {
        return try {
            ContextCompat.startForegroundService(context, intent)
            true
        } catch (error: IllegalStateException) {
            Log.e(TAG, "Service start blocked", error)
            false
        } catch (error: SecurityException) {
            Log.e(TAG, "Service start denied", error)
            false
        }
    }

    private companion object {
        const val TAG = "StrideLauncher"
    }
}
