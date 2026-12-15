package com.stride.app.service

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.stride.app.data.local.prefs.StridePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

// Notes when the step service starts and stops so a silent kill by the phone can be noticed
@Singleton
class ServiceHealthTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: StridePreferences
) {
    suspend fun markStarted() {
        try {
            preferences.onServiceStarted(bootCount(), buildTime(), System.currentTimeMillis())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Could not save service start", error)
        }
    }

    // The write is awaited for a moment because the process can end right after the service
    // Without it a normal stop could look like a kill
    fun markStopped() {
        try {
            runBlocking(Dispatchers.IO) {
                withTimeoutOrNull(STOP_WRITE_TIMEOUT_MILLIS) { preferences.onServiceStopped() }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Could not save service stop", error)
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
        const val STOP_WRITE_TIMEOUT_MILLIS = 500L
    }
}
