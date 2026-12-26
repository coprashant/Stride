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
import com.stride.app.data.sensor.StepSensorDataSource
import com.stride.app.domain.repository.StepRepository
import com.stride.app.service.ServiceLauncher
import com.stride.app.service.StepTrackingService
import com.stride.app.widget.WidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

// Safety net that reads the sensor and makes sure a row exists for the new day
// Hardware counters are reconciled regularly, and the worker restarts the service where Android permits.
@HiltWorker
class DayRolloverWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val stepRepository: StepRepository,
    private val sensorDataSource: StepSensorDataSource,
    private val widgetUpdater: WidgetUpdater,
    private val serviceLauncher: ServiceLauncher
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val serviceRunningOrStarted = StepTrackingService.isRunningOrStarting ||
                serviceLauncher.startStepTracking()
            if (!serviceRunningOrStarted) {
                // If Android blocks foreground startup, reconcile with a one-shot listener.
                sensorDataSource.readOnce()?.let { stepRepository.recordSensorReading(it) }
            }
            stepRepository.ensureTodayRow()
            widgetUpdater.refresh(force = true)
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Day rollover failed", error)
            if (runAttemptCount >= MAX_ATTEMPTS) Result.failure() else Result.retry()
        }
    }

    companion object {
        private const val TAG = "DayRolloverWorker"
        private const val MAX_ATTEMPTS = 3
        private const val REPEAT_MINUTES = 15L

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DayRolloverWorker>(
                REPEAT_MINUTES,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                Constants.ROLLOVER_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun runOnce(context: Context) {
            val request = OneTimeWorkRequestBuilder<DayRolloverWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                Constants.ROLLOVER_ONCE_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
