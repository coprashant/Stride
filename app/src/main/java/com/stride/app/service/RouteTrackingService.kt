package com.stride.app.service

import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.stride.app.core.Constants
import com.stride.app.data.sensor.LocationDataSource
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.usecase.FinishActivityUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Foreground route recorder
@AndroidEntryPoint
class RouteTrackingService : LifecycleService() {

    @Inject lateinit var locationDataSource: LocationDataSource
    @Inject lateinit var activityRepository: ActivityRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var finishActivity: FinishActivityUseCase
    @Inject lateinit var notificationFactory: NotificationFactory

    private var trackingJob: Job? = null
    private var observerJob: Job? = null
    private var latestActivity: Activity? = null
    private var latestUnits: UnitSystem = UnitSystem.METRIC
    private var lastNotifyAt = 0L
    private var pendingNotify: Job? = null

    private val notificationManager: NotificationManager by lazy {
        getSystemService(NotificationManager::class.java)
    }

    override fun onCreate() {
        super.onCreate()
        notificationFactory.createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        val started = startForegroundSafely(
            Constants.ROUTE_NOTIFICATION_ID,
            notificationFactory.buildRouteNotification(latestActivity, latestUnits, System.currentTimeMillis()),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        )
        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }
        isRunning = true

        // Handle action intents
        when (intent?.action) {
            ACTION_PAUSE -> lifecycleScope.launch {
                safely { activityRepository.getActive()?.let { activityRepository.pause(it.id) } }
            }
            ACTION_RESUME -> lifecycleScope.launch {
                safely { activityRepository.getActive()?.let { activityRepository.resume(it.id) } }
            }
            ACTION_FINISH -> lifecycleScope.launch {
                safely { finishActivity() }
            }
        }

        startTracking()
        return START_STICKY
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startTracking() {
        if (trackingJob?.isActive == true) return

        trackingJob = lifecycleScope.launch {
            val active = activityRepository.getActive()
            if (active == null) {
                stopSelf()
                return@launch
            }
            val activityId = active.id
            latestActivity = active

            if (observerJob?.isActive != true) {
                observerJob = launch {
                    combine(activityRepository.observeActive(), settingsRepository.units) { activity, units ->
                        activity to units
                    }.collect { (activity, units) ->
                        if (activity == null) {
                            pendingNotify?.cancel()
                            stopSelf()
                        } else {
                            // Pause and resume must show at once. Distance updates arrive with every
                            // location fix so they are limited to a few seconds apart
                            val stateChanged = latestActivity?.isPaused != activity.isPaused ||
                                latestUnits != units || lastNotifyAt == 0L
                            latestActivity = activity
                            latestUnits = units
                            scheduleNotification(immediate = stateChanged)
                        }
                    }
                }
            }

            // Location updates stop while paused so the GPS chip can sleep
            activityRepository.observeActive()
                .map { it?.isPaused == true }
                .distinctUntilChanged()
                .flatMapLatest { paused -> if (paused) emptyFlow<Location>() else locationDataSource.updates() }
                .filter { it.hasAccuracy() && it.accuracy <= Constants.MAX_LOCATION_ACCURACY_METERS }
                .catch { error ->
                    Log.e(TAG, "Location stream failed", error)
                    stopSelf()
                }
                .collect { location -> savePoint(activityId, location) }
        }
    }

    private fun scheduleNotification(immediate: Boolean) {
        val wait = Constants.NOTIFY_MIN_INTERVAL_MILLIS - (SystemClock.elapsedRealtime() - lastNotifyAt)
        if (immediate || wait <= 0L) {
            pendingNotify?.cancel()
            pendingNotify = null
            showNotification()
        } else if (pendingNotify == null) {
            // One delayed redraw is enough because it always uses the newest values
            pendingNotify = lifecycleScope.launch {
                delay(wait)
                pendingNotify = null
                showNotification()
            }
        }
    }

    private fun showNotification() {
        val activity = latestActivity ?: return
        lastNotifyAt = SystemClock.elapsedRealtime()
        notificationManager.notify(
            Constants.ROUTE_NOTIFICATION_ID,
            notificationFactory.buildRouteNotification(activity, latestUnits, System.currentTimeMillis())
        )
    }

    private suspend fun savePoint(activityId: Long, location: Location) {
        if (latestActivity?.isPaused == true) return
        safely {
            activityRepository.addPoint(
                activityId,
                RoutePoint(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timestamp = location.time,
                    altitude = altitudeOf(location),
                    speedMps = if (location.hasSpeed()) location.speed.toDouble() else null,
                    accuracyMeters = location.accuracy
                )
            )
        }
    }

    // Height above sea level is used when the phone offers it
    private fun altitudeOf(location: Location): Double? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && location.hasMslAltitude() ->
            location.mslAltitudeMeters
        location.hasAltitude() -> location.altitude
        else -> null
    }

    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Recording step failed", error)
        }
    }

    override fun onDestroy() {
        isRunning = false
        observerJob?.cancel()
        observerJob = null
        trackingJob?.cancel()
        trackingJob = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_PAUSE = "com.stride.app.action.PAUSE"
        const val ACTION_RESUME = "com.stride.app.action.RESUME"
        const val ACTION_FINISH = "com.stride.app.action.FINISH"
        private const val TAG = "RouteTrackingService"

        // Track active service state
        @Volatile
        var isRunning: Boolean = false
            private set
    }
}