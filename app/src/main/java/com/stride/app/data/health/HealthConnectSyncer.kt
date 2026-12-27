package com.stride.app.data.health

import android.os.Build
import android.os.RemoteException
import android.util.Log
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Device
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.health.HealthSyncPlanner
import com.stride.app.core.health.HealthSyncState
import com.stride.app.data.local.db.dao.ActivityDao
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.data.mapper.toDomain
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class HealthSyncResult {
    SYNCED,
    DISABLED,
    UNAVAILABLE,
    NO_PERMISSION,
    RETRY
}

// Copies daily steps and finished activities into Health Connect
// Every record has a stable client id so a repeated write replaces the record and never doubles it
@Singleton
class HealthConnectSyncer @Inject constructor(
    private val dataSource: HealthConnectDataSource,
    private val preferences: StridePreferences,
    private val dailyStepDao: DailyStepDao,
    private val activityDao: ActivityDao,
    private val dateProvider: AdDateProvider,
    private val dispatchers: DispatcherProvider
) {
    private val mutex = Mutex()

    suspend fun sync(): HealthSyncResult = mutex.withLock {
        withContext(dispatchers.io) { run() }
    }

    private suspend fun run(): HealthSyncResult {
        if (!preferences.isHealthConnectEnabled()) return HealthSyncResult.DISABLED
        if (dataSource.availability() != HealthConnectAvailability.AVAILABLE) {
            return HealthSyncResult.UNAVAILABLE
        }

        val granted = try {
            dataSource.grantedPermissions()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Could not read Health Connect permissions", error)
            return HealthSyncResult.RETRY
        }
        if (granted.isEmpty()) return HealthSyncResult.NO_PERMISSION

        val saved = preferences.healthSyncState()
        val steps = saved.steps.toMutableMap()
        val activities = saved.activities.toMutableMap()
        val device = Device(type = Device.TYPE_PHONE, manufacturer = Build.MANUFACTURER, model = Build.MODEL)
        val today = dateProvider.today()
        val now = dateProvider.nowMillis()
        val zone = dateProvider.zone()

        var result = HealthSyncResult.SYNCED
        try {
            syncSteps(granted, steps, today, now, zone, device)
            syncActivities(granted, activities, today, now, zone, device)
        } catch (error: CancellationException) {
            throw error
        } catch (error: SecurityException) {
            Log.w(TAG, "Health Connect permission was removed during sync", error)
            result = HealthSyncResult.NO_PERMISSION
        } catch (error: IOException) {
            Log.w(TAG, "Health Connect sync will be retried", error)
            result = HealthSyncResult.RETRY
        } catch (error: RemoteException) {
            Log.w(TAG, "Health Connect sync will be retried", error)
            result = HealthSyncResult.RETRY
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Health Connect sync will be retried", error)
            result = HealthSyncResult.RETRY
        } finally {
            // Progress is kept even when the run stops early
            withContext(NonCancellable) {
                preferences.saveHealthSyncState(HealthSyncState(steps, activities))
            }
        }
        return result
    }

    private suspend fun syncSteps(
        granted: Set<String>,
        written: MutableMap<String, Long>,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
        device: Device
    ) {
        if (HealthConnectPermissions.steps !in granted) return
        val from = HealthSyncPlanner.firstSyncedDate(today).toString()
        written.keys.removeAll { it < from }

        dailyStepDao.getRange(from, today.toString()).forEach { row ->
            val count = HealthSyncPlanner.stepCount(row.steps) ?: return@forEach
            val date = runCatching { LocalDate.parse(row.adDate) }.getOrNull() ?: return@forEach
            val window = HealthSyncPlanner.stepWindow(date, row.updatedAt, today, now, zone)
                ?: return@forEach
            if (written[row.adDate] == window.version) return@forEach

            insert(listOf(HealthConnectRecordMapper.stepsRecord(count, window, zone, device)))
            written[row.adDate] = window.version
        }
    }

    private suspend fun syncActivities(
        granted: Set<String>,
        written: MutableMap<Long, String>,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
        device: Device
    ) {
        if (HealthConnectPermissions.exercise !in granted) return

        val existing = activityDao.finishedStartTimes().toSet()
        written.keys.filter { it !in existing }.forEach { startTime ->
            deleteActivity(startTime, granted)
            written.remove(startTime)
        }

        val wantedParts = wantedParts(granted)
        val windowStart = HealthSyncPlanner.firstSyncedDate(today)
            .atStartOfDay(zone).toInstant().toEpochMilli()
        activityDao.finishedSince(windowStart).forEach { activity ->
            val token = HealthSyncPlanner.activityToken(activity.title, wantedParts)
            if (written[activity.startTime] == token) return@forEach

            val points = if (HealthConnectPermissions.route in granted) {
                activityDao.getPoints(activity.id).map { it.toDomain() }
            } else {
                emptyList()
            }
            val write = HealthConnectRecordMapper.activityWrite(
                activity = activity,
                points = points,
                granted = granted,
                zone = zone,
                version = now,
                device = device
            )
            if (write != null) {
                val inserted = insert(write.records)
                // A route that Health Connect refuses must not keep the whole activity out
                if (!inserted && (write.parts and HealthSyncPlanner.PART_ROUTE) != 0) {
                    HealthConnectRecordMapper.activityWrite(
                        activity = activity,
                        points = points,
                        granted = granted,
                        zone = zone,
                        version = now,
                        device = device,
                        includeRoute = false
                    )?.let { insert(it.records) }
                }
            }
            written[activity.startTime] = token
        }
    }

    private suspend fun deleteActivity(startTime: Long, granted: Set<String>) {
        if (HealthConnectPermissions.exercise in granted) {
            dataSource.deleteByClientIds(
                ExerciseSessionRecord::class,
                listOf(HealthSyncPlanner.activityClientId(startTime))
            )
        }
        if (HealthConnectPermissions.distance in granted) {
            dataSource.deleteByClientIds(
                DistanceRecord::class,
                listOf(HealthSyncPlanner.distanceClientId(startTime))
            )
        }
        if (HealthConnectPermissions.calories in granted) {
            dataSource.deleteByClientIds(
                ActiveCaloriesBurnedRecord::class,
                listOf(HealthSyncPlanner.caloriesClientId(startTime))
            )
        }
    }

    // False means Health Connect rejected the data itself, and other failures are thrown
    private suspend fun insert(records: List<Record>): Boolean {
        return try {
            dataSource.insert(records)
            true
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Health Connect rejected a record", error)
            false
        }
    }

    private fun wantedParts(granted: Set<String>): Int {
        var parts = 0
        if (HealthConnectPermissions.route in granted) parts = parts or HealthSyncPlanner.PART_ROUTE
        if (HealthConnectPermissions.distance in granted) parts = parts or HealthSyncPlanner.PART_DISTANCE
        if (HealthConnectPermissions.calories in granted) parts = parts or HealthSyncPlanner.PART_CALORIES
        return parts
    }

    private companion object {
        const val TAG = "HealthConnectSyncer"
    }
}
