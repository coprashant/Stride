package com.stride.app.service

import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.stride.app.core.Constants
import com.stride.app.core.flow.throttleLatest
import com.stride.app.data.sensor.StepSensorDataSource
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.StepSensorReading
import com.stride.app.domain.usecase.ObserveTodayStepsUseCase
import com.stride.app.domain.usecase.RecordSensorReadingUseCase
import com.stride.app.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

// Foreground step tracker
@AndroidEntryPoint
class StepTrackingService : LifecycleService() {

    @Inject lateinit var sensorDataSource: StepSensorDataSource
    @Inject lateinit var recordSensorReading: RecordSensorReadingUseCase
    @Inject lateinit var observeTodaySteps: ObserveTodayStepsUseCase
    @Inject lateinit var notificationFactory: NotificationFactory
    @Inject lateinit var goalNotifier: GoalNotifier
    @Inject lateinit var widgetUpdater: WidgetUpdater
    @Inject lateinit var healthTracker: ServiceHealthTracker

    private var trackingJob: Job? = null
    private var latestToday: DailySteps? = null

    private val notificationManager: NotificationManager by lazy {
        getSystemService(NotificationManager::class.java)
    }

    override fun onCreate() {
        super.onCreate()
        notificationFactory.createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        // Promote to foreground quickly
        val started = startForegroundSafely(
            Constants.STEP_NOTIFICATION_ID,
            currentNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
        )
        if (!started || !sensorDataSource.isAvailable) {
            markStartFailed()
            stopSelf()
            return START_NOT_STICKY
        }

        markStarted()
        startTracking()
        return START_STICKY
    }

    private fun currentNotification() = latestToday
        ?.let { notificationFactory.buildStepNotification(it.steps, it.goal) }
        ?: notificationFactory.buildStartingNotification()

    private fun startTracking() {
        if (trackingJob?.isActive == true) return

        trackingJob = lifecycleScope.launch {
            // Record start health
            healthTracker.markStarted()
            launch {
                sensorDataSource.readings()
                    .catch { error ->
                        Log.e(TAG, "Step sensor stream failed", error)
                        stopSelf()
                    }
                    .collect { reading -> saveReading(reading) }
            }
            launch {
                // Steps arrive in small batches so the notification and goal check run every few seconds
                observeTodaySteps()
                    .throttleLatest(NOTIFY_INTERVAL_MILLIS)
                    .catch { error -> Log.e(TAG, "Today stream failed", error) }
                    .collect { today ->
                        val previous = latestToday
                        latestToday = today
                        val changed = previous?.steps != today.steps || previous?.goal != today.goal
                        if (changed) {
                            notificationManager.notify(
                                Constants.STEP_NOTIFICATION_ID,
                                notificationFactory.buildStepNotification(today.steps, today.goal)
                            )
                        }
                        notifyGoalSafely(today)
                        widgetUpdater.refresh()
                    }
            }
        }
    }

    private suspend fun saveReading(reading: StepSensorReading) {
        try {
            recordSensorReading(reading)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Could not save sensor reading", error)
        }
    }

    private suspend fun notifyGoalSafely(today: DailySteps) {
        try {
            goalNotifier.onProgress(today)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Goal notification failed", error)
        }
    }

    override fun onDestroy() {
        markStopped()
        // Mark stop when started
        if (trackingJob != null) healthTracker.markStopped()
        trackingJob?.cancel()
        trackingJob = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "StepTrackingService"
        private const val NOTIFY_INTERVAL_MILLIS = 2_000L

        // Track active step service
        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        private var startRequested: Boolean = false

        val isRunningOrStarting: Boolean
            get() = isRunning || startRequested

        internal fun markStartRequested() {
            startRequested = true
        }

        internal fun markStartFailed() {
            startRequested = false
        }

        private fun markStarted() {
            startRequested = false
            isRunning = true
        }

        private fun markStopped() {
            startRequested = false
            isRunning = false
        }
    }
}