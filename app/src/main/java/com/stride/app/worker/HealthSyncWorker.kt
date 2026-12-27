package com.stride.app.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.stride.app.core.Constants
import com.stride.app.data.health.HealthConnectSyncer
import com.stride.app.data.health.HealthSyncResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

// Writes new steps and finished activities to Health Connect while the user has sync turned on
@HiltWorker
class HealthSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncer: HealthConnectSyncer
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            when (syncer.sync()) {
                HealthSyncResult.RETRY -> if (runAttemptCount >= MAX_ATTEMPTS) Result.success() else Result.retry()
                else -> Result.success()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Health Connect sync failed", error)
            if (runAttemptCount >= MAX_ATTEMPTS) Result.success() else Result.retry()
        }
    }

    companion object {
        private const val TAG = "HealthSyncWorker"
        private const val MAX_ATTEMPTS = 3
        private const val REPEAT_MINUTES = 30L

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(
                REPEAT_MINUTES,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                Constants.HEALTH_SYNC_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun runOnce(context: Context) {
            val request = OneTimeWorkRequestBuilder<HealthSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                Constants.HEALTH_SYNC_ONCE_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            val manager = WorkManager.getInstance(context)
            manager.cancelUniqueWork(Constants.HEALTH_SYNC_PERIODIC_WORK)
            manager.cancelUniqueWork(Constants.HEALTH_SYNC_ONCE_WORK)
        }
    }
}
