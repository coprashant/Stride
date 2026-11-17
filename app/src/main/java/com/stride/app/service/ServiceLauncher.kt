package com.stride.app.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.stride.app.core.permission.PermissionUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceLauncher @Inject constructor(
    @ApplicationContext private val context: Context
) {

    // Returns false when permission is missing or the system blocks the start
    fun startStepTracking(): Boolean {
        if (!PermissionUtils.hasActivityRecognition(context)) return false
        return start(Intent(context, StepTrackingService::class.java))
    }

    fun startRouteTracking(): Boolean {
        if (!PermissionUtils.hasLocation(context)) return false
        return start(Intent(context, RouteTrackingService::class.java))
    }

    fun stopRouteTracking() {
        context.stopService(Intent(context, RouteTrackingService::class.java))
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
