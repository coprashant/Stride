package com.stride.app.data.repository

import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.core.math.GeoMath
import com.stride.app.data.local.db.dao.ActivityDao
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.data.local.db.entity.RoutePointEntity
import com.stride.app.data.mapper.toDomain
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.repository.ActivityRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class ActivityRepositoryImpl @Inject constructor(
    private val dao: ActivityDao,
    private val dateProvider: AdDateProvider,
    private val bsConverter: BsDateConverter,
    private val dispatchers: DispatcherProvider
) : ActivityRepository {

    // All writes go through one lock so service updates and button taps never overlap
    private val writeMutex = Mutex()

    override fun observeActive(): Flow<Activity?> =
        dao.observeActive().map { it?.toDomain(bsConverter) }

    override fun observeFinished(): Flow<List<Activity>> =
        dao.observeFinished()
            .map { list -> list.map { it.toDomain(bsConverter) } }
            .flowOn(dispatchers.default)

    override fun observeActivity(id: Long): Flow<Activity?> =
        dao.observe(id).map { it?.toDomain(bsConverter) }

    override fun observePoints(id: Long): Flow<List<RoutePoint>> =
        dao.observePoints(id).map { list -> list.map { it.toDomain() } }

    override suspend fun getActive(): Activity? = withContext(dispatchers.io) {
        dao.getActive()?.toDomain(bsConverter)
    }

    override suspend fun getActivity(id: Long): Activity? = withContext(dispatchers.io) {
        dao.get(id)?.toDomain(bsConverter)
    }

    override suspend fun getPoints(id: Long): List<RoutePoint> = withContext(dispatchers.io) {
        dao.getPoints(id).map { it.toDomain() }
    }

    override suspend fun getLastPointTime(id: Long): Long? = withContext(dispatchers.io) {
        dao.getLastPoint(id)?.timestamp
    }

    override suspend fun start(type: ActivityType): Long = writeMutex.withLock {
        withContext(dispatchers.io) {
            val today = dateProvider.today()
            dao.insert(
                ActivityEntity(
                    startTime = dateProvider.nowMillis(),
                    endTime = null,
                    distanceMeters = 0.0,
                    adDate = today.toString(),
                    bsDate = bsConverter.toDualDate(today).bsText,
                    type = type.name,
                    title = "",
                    pausedAt = null,
                    pausedTotalMillis = 0L,
                    movingTimeMillis = 0L,
                    elevationGainMeters = 0.0,
                    maxSpeedMps = 0.0,
                    caloriesKcal = 0
                )
            )
        }
    }

    override suspend fun addPoint(id: Long, point: RoutePoint) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val activity = dao.get(id) ?: return@withContext
                // Points that arrive while paused or after the end are dropped
                if (activity.endTime != null || activity.pausedAt != null) return@withContext

                val last = dao.getLastPoint(id)
                val smoothedAltitude = smoothAltitude(last?.altitude, point.altitude)

                var distance = activity.distanceMeters
                var moving = activity.movingTimeMillis
                var gain = activity.elevationGainMeters
                var maxSpeed = activity.maxSpeedMps

                if (last != null) {
                    val dt = point.timestamp - last.timestamp
                    if (dt <= 0L) return@withContext

                    // A long gap means the signal was lost so the new point only becomes the anchor
                    if (dt <= Constants.MAX_POINT_GAP_MILLIS) {
                        val meters = GeoMath.distanceMeters(
                            last.latitude, last.longitude, point.latitude, point.longitude
                        )
                        // Tiny moves are GPS noise
                        if (meters < Constants.MIN_ROUTE_STEP_METERS) return@withContext
                        val speed = meters / (dt / 1000.0)
                        // A huge jump is a bad GPS fix
                        if (speed > Constants.MAX_PLAUSIBLE_SPEED_MPS) return@withContext

                        distance += meters
                        if (speed >= Constants.MOVING_MIN_SPEED_MPS) moving += dt
                        maxSpeed = max(maxSpeed, point.speedMps ?: speed)

                        val previousAltitude = last.altitude
                        if (smoothedAltitude != null && previousAltitude != null) {
                            val rise = smoothedAltitude - previousAltitude
                            if (rise > 0.0) gain += rise
                        }
                    }
                }

                dao.insertPoint(
                    RoutePointEntity(
                        sessionId = id,
                        latitude = point.latitude,
                        longitude = point.longitude,
                        timestamp = point.timestamp,
                        altitude = smoothedAltitude,
                        speed = point.speedMps
                    )
                )
                dao.update(
                    activity.copy(
                        distanceMeters = distance,
                        movingTimeMillis = moving,
                        elevationGainMeters = gain,
                        maxSpeedMps = maxSpeed
                    )
                )
            }
        }
    }

    // GPS altitude is noisy so each value is blended with the previous one
    private fun smoothAltitude(previous: Double?, raw: Double?): Double? {
        if (raw == null) return previous
        if (previous == null) return raw
        return previous * (1.0 - Constants.ALTITUDE_SMOOTHING) + raw * Constants.ALTITUDE_SMOOTHING
    }

    override suspend fun pause(id: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val activity = dao.get(id) ?: return@withContext
                if (activity.endTime != null || activity.pausedAt != null) return@withContext
                dao.update(activity.copy(pausedAt = dateProvider.nowMillis()))
            }
        }
    }

    override suspend fun resume(id: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val activity = dao.get(id) ?: return@withContext
                val pausedAt = activity.pausedAt ?: return@withContext
                if (activity.endTime != null) return@withContext
                val pausedFor = (dateProvider.nowMillis() - pausedAt).coerceAtLeast(0L)
                dao.update(
                    activity.copy(
                        pausedAt = null,
                        pausedTotalMillis = activity.pausedTotalMillis + pausedFor
                    )
                )
            }
        }
    }

    override suspend fun finish(id: Long, weightKg: Int, endTimeOverride: Long?): Boolean {
        return writeMutex.withLock {
            withContext(dispatchers.io) {
                val activity = dao.get(id) ?: return@withContext false
                if (activity.endTime != null) return@withContext true

                if (activity.distanceMeters < Constants.MIN_SAVE_DISTANCE_METERS) {
                    dao.delete(id)
                    return@withContext false
                }

                val end = endTimeOverride ?: dateProvider.nowMillis()
                var pausedTotal = activity.pausedTotalMillis
                val pausedAt = activity.pausedAt
                if (pausedAt != null) pausedTotal += (end - pausedAt).coerceAtLeast(0L)

                val avgSpeedKmh = if (activity.movingTimeMillis > 0L) {
                    activity.distanceMeters / (activity.movingTimeMillis / 1000.0) * 3.6
                } else {
                    0.0
                }
                val calories = FitnessEstimator.activityCalories(
                    ActivityType.fromName(activity.type),
                    avgSpeedKmh,
                    activity.movingTimeMillis,
                    weightKg
                )
                dao.update(
                    activity.copy(
                        endTime = end,
                        pausedAt = null,
                        pausedTotalMillis = pausedTotal,
                        caloriesKcal = calories
                    )
                )
                true
            }
        }
    }

    override suspend fun rename(id: Long, title: String) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val activity = dao.get(id) ?: return@withContext
                dao.update(activity.copy(title = title.trim()))
            }
        }
    }

    override suspend fun delete(id: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) { dao.delete(id) }
        }
    }
}
