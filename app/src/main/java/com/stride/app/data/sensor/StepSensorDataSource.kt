package com.stride.app.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class StepSensorDataSource @Inject constructor(
    @ApplicationContext context: Context
) {
    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val contentResolver = context.contentResolver

    val isAvailable: Boolean get() = stepSensor != null

    fun bootCount(): Int =
        Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)

    // Emits the raw counter value which is steps since last device reboot
    fun readings(): Flow<Long> = stream(REPORT_LATENCY_MICROS)

    // One fresh value without the service and null when none arrives in time
    suspend fun readOnce(): Long? = withTimeoutOrNull(READ_ONCE_TIMEOUT_MILLIS) {
        stream(0).first()
    }

    private fun stream(latencyMicros: Int): Flow<Long> = callbackFlow {
        val manager = sensorManager
        val sensor = stepSensor
        if (manager == null || sensor == null) {
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(event.values[0].toLong())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        // A small report latency lets the hardware batch events to save battery
        manager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_NORMAL,
            latencyMicros
        )
        awaitClose { manager.unregisterListener(listener) }
    }.conflate()

    private companion object {
        const val REPORT_LATENCY_MICROS = 5_000_000
        const val READ_ONCE_TIMEOUT_MILLIS = 8_000L
    }
}
