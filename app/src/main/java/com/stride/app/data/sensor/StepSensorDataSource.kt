package com.stride.app.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.stride.app.domain.model.StepSensorReading
import com.stride.app.domain.model.StepSensorSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class StepSensorDataSource @Inject constructor(
    @ApplicationContext context: Context
) {
    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val counterSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val detectorSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val accelerometerSensor: Sensor? =
        if (detectorSensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
    private val fallbackSensor: Sensor? = detectorSensor ?: accelerometerSensor
    private val fallbackSource: StepSensorSource =
        if (detectorSensor != null) StepSensorSource.DETECTOR else StepSensorSource.ACCELEROMETER
    private val contentResolver = context.contentResolver

    val isAvailable: Boolean
        get() = counterSensor != null || fallbackSensor != null

    fun bootCount(): Int =
        Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)

    fun readings(): Flow<StepSensorReading> = stream(REPORT_LATENCY_MICROS)

    suspend fun readOnce(): StepSensorReading? = withTimeoutOrNull(READ_ONCE_TIMEOUT_MILLIS) {
        stream(0).first()
    }

    private fun stream(latencyMicros: Int): Flow<StepSensorReading> = callbackFlow {
        val manager = sensorManager
        val counter = counterSensor
        val fallback = fallbackSensor
        if (manager == null || (counter == null && fallback == null)) {
            close(StepSensorUnavailableException())
            return@callbackFlow
        }

        val lock = Any()
        val accelerometerDetector = AccelerometerStepDetector()
        val startedAt = SystemClock.elapsedRealtime()
        var lastCounterAt = 0L
        var counterSeen = false
        var usingFallback = counter == null
        var bufferedFallbackSteps = 0L
        var fallbackFlushJob: Job? = null

        fun emitCounter(rawCounter: Float) {
            val now = SystemClock.elapsedRealtime()
            synchronized(lock) {
                counterSeen = true
                lastCounterAt = now
                usingFallback = false
                bufferedFallbackSteps = 0L
                fallbackFlushJob?.cancel()
                fallbackFlushJob = null
            }
            trySend(
                StepSensorReading.counter(
                    rawCounter = rawCounter.toLong(),
                    bootedAtMillis = bootedAtMillis()
                )
            )
        }

        fun flushFallbackIfStale() {
            val steps = synchronized(lock) {
                val now = SystemClock.elapsedRealtime()
                val reference = if (counterSeen) lastCounterAt else startedAt
                if (usingFallback || now - reference >= COUNTER_STALE_MILLIS) {
                    usingFallback = true
                    val buffered = bufferedFallbackSteps
                    bufferedFallbackSteps = 0L
                    fallbackFlushJob = null
                    buffered
                } else {
                    0L
                }
            }
            if (steps > 0L) trySend(StepSensorReading.increment(fallbackSource, steps))
        }

        fun onFallbackStep(steps: Long) {
            if (steps <= 0L) return
            synchronized(lock) {
                if (usingFallback) {
                    trySend(StepSensorReading.increment(fallbackSource, steps))
                    return
                }
                bufferedFallbackSteps += steps
                val now = SystemClock.elapsedRealtime()
                val reference = if (counterSeen) lastCounterAt else startedAt
                val remaining = COUNTER_STALE_MILLIS - (now - reference)
                if (remaining <= 0L) {
                    return@synchronized
                }
                if (fallbackFlushJob?.isActive != true) {
                    fallbackFlushJob = launch {
                        delay(remaining)
                        flushFallbackIfStale()
                    }
                }
            }
            flushFallbackIfStale()
        }

        val counterListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                emitCounter(event.values.firstOrNull() ?: 0f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val fallbackListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val steps = when (fallbackSource) {
                    StepSensorSource.DETECTOR -> 1L
                    StepSensorSource.ACCELEROMETER ->
                        if (
                            accelerometerDetector.onSample(
                                event.values[0],
                                event.values[1],
                                event.values[2],
                                event.timestamp
                            )
                        ) 1L else 0L
                    StepSensorSource.COUNTER -> 0L
                }
                onFallbackStep(steps)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        var counterRegistered = false
        var fallbackRegistered = false
        if (counter != null) {
            counterRegistered = register(
                manager,
                counterListener,
                counter,
                SensorManager.SENSOR_DELAY_NORMAL,
                latencyMicros
            )
        }
        if (
            fallback != null &&
            (fallbackSource == StepSensorSource.DETECTOR ||
                fallbackSource == StepSensorSource.ACCELEROMETER)
        ) {
            fallbackRegistered = register(
                manager,
                fallbackListener,
                fallback,
                SensorManager.SENSOR_DELAY_NORMAL,
                0
            )
        }
        if (!counterRegistered) {
            usingFallback = fallbackRegistered
            flushFallbackIfStale()
        }
        if (!counterRegistered && !fallbackRegistered) {
            close(StepSensorUnavailableException("No step sensor could be registered"))
            return@callbackFlow
        }

        awaitClose {
            synchronized(lock) { fallbackFlushJob?.cancel() }
            if (counterRegistered) manager.unregisterListener(counterListener)
            if (fallbackRegistered) manager.unregisterListener(fallbackListener)
        }
    }.buffer(Channel.UNLIMITED)

    private fun register(
        manager: SensorManager,
        listener: SensorEventListener,
        sensor: Sensor,
        delay: Int,
        maxReportLatencyMicros: Int
    ): Boolean {
        return try {
            val registered = manager.registerListener(
                listener,
                sensor,
                delay,
                maxReportLatencyMicros
            )
            if (!registered) Log.w(TAG, "Sensor registration failed for ${sensor.name}")
            registered
        } catch (error: SecurityException) {
            Log.e(TAG, "Sensor permission denied for ${sensor.name}", error)
            false
        }
    }

    private fun bootedAtMillis(): Long =
        (System.currentTimeMillis() - SystemClock.elapsedRealtime()).coerceAtLeast(0L)

    private companion object {
        const val TAG = "StepSensorDataSource"
        const val REPORT_LATENCY_MICROS = 5_000_000
        const val READ_ONCE_TIMEOUT_MILLIS = 8_000L
        const val COUNTER_STALE_MILLIS = 15_000L
    }
}

class StepSensorUnavailableException(message: String = "No step sensor is available") :
    IllegalStateException(message)

internal class AccelerometerStepDetector {
    private var gravity = SensorManager.GRAVITY_EARTH
    private var initialized = false
    private var armed = true
    private var lastStepNanos = 0L

    fun onSample(x: Float, y: Float, z: Float, timestampNanos: Long): Boolean {
        val magnitude = sqrt(x * x + y * y + z * z)
        if (!initialized) {
            gravity = magnitude
            initialized = true
            return false
        }
        gravity = GRAVITY_FILTER * gravity + (1f - GRAVITY_FILTER) * magnitude
        val linearMagnitude = magnitude - gravity
        if (linearMagnitude < REARM_THRESHOLD) armed = true
        if (
            !armed ||
            linearMagnitude < STEP_THRESHOLD ||
            timestampNanos - lastStepNanos < MIN_STEP_INTERVAL_NANOS
        ) {
            return false
        }
        armed = false
        lastStepNanos = timestampNanos
        return true
    }

    private companion object {
        const val GRAVITY_FILTER = 0.85f
        const val STEP_THRESHOLD = 1.1f
        const val REARM_THRESHOLD = 0.35f
        const val MIN_STEP_INTERVAL_NANOS = 250_000_000L
    }
}
