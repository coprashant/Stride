package com.stride.app.data.health

import android.util.Log
import com.stride.app.data.local.prefs.StridePreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

// What the settings screen needs to turn Health Connect sync on and off
@Singleton
class HealthConnectController @Inject constructor(
    private val dataSource: HealthConnectDataSource,
    private val preferences: StridePreferences,
    private val scheduler: HealthSyncScheduler
) {
    val enabled: Flow<Boolean> = preferences.healthConnectEnabled

    fun availability(): HealthConnectAvailability = dataSource.availability()

    suspend fun hasAnyPermission(): Boolean = try {
        dataSource.grantedPermissions().isNotEmpty()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w(TAG, "Could not read Health Connect permissions", error)
        false
    }

    // Safe to call again after access is granted again
    suspend fun enable() {
        preferences.setHealthConnectEnabled(true)
        scheduler.schedulePeriodic()
        scheduler.syncSoon()
    }

    // Records that are already in Health Connect stay there and the user manages them in that app
    suspend fun disable() {
        preferences.setHealthConnectEnabled(false)
        scheduler.cancel()
    }

    private companion object {
        const val TAG = "HealthConnectController"
    }
}
