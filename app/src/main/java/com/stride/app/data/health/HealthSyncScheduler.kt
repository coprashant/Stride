package com.stride.app.data.health

import android.content.Context
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.domain.repository.HealthSyncTrigger
import com.stride.app.worker.HealthSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: StridePreferences
) : HealthSyncTrigger {
    // Called at app start so the repeating job exists again after an update or a reboot
    suspend fun schedulePeriodicIfEnabled() {
        if (preferences.isHealthConnectEnabled()) HealthSyncWorker.schedule(context)
    }

    fun schedulePeriodic() = HealthSyncWorker.schedule(context)

    fun syncSoon() = HealthSyncWorker.runOnce(context)

    // Used after an activity is saved so it shows up in Health Connect without waiting
    override suspend fun syncSoonIfEnabled() {
        if (preferences.isHealthConnectEnabled()) HealthSyncWorker.runOnce(context)
    }

    fun cancel() = HealthSyncWorker.cancel(context)
}
