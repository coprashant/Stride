package com.stride.app.service

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.stride.app.data.local.prefs.StridePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

// Notes when the step service starts and stops so a silent kill by the phone can be noticed
@Singleton
class ServiceHealthTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: StridePreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun markStarted() {
        try {
            preferences.onServiceStarted(bootCount(), buildTime(), System.currentTimeMillis())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Could not save service start", error)
        }
    }

    // Runs in its own scope because the service scope ends right away
    fun markStopped() {
        scope.launch {
            try {
                preferences.onServiceStopped()
            } catch (error: Exception) {
                Log.e(TAG, "Could not save service stop", error)
            }
        }
    }

    private fun bootCount(): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    @Suppress("DEPRECATION")
    private fun buildTime(): Long = try {
        context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    } catch (error: Exception) {
        0L
    }

    private companion object {
        const val TAG = "ServiceHealthTracker"
    }
}
