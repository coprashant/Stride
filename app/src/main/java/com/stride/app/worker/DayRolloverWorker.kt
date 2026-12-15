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
import com.stride.app.widget.WidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

// Safety net that reads the sensor and makes sure a row exists for the new day
// Raw step counting itself stays correct because the sensor counts in hardware
@HiltWorker
class DayRolloverWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val stepRepository: StepRepository,
    private val sensorDataSource: StepSensorDataSource,
    private val widgetUpdater: WidgetUpdater
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            // Fresh reading so late steps land on the right day
            sensorDataSource.readOnce()?.let { stepRepository.recordSensorReading(it) }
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
        private const val REPEAT_HOURS = 3L

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DayRolloverWorker>(REPEAT_HOURS, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                Constants.ROLLOVER_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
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
