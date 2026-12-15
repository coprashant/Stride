package com.stride.app.data.repository

import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.core.math.GeoMath
import com.stride.app.core.math.RouteGap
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
import kotlinx.coroutines.flow.distinctUntilChanged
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
            // Same rows again means nothing changed so skip the mapping
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain(bsConverter) } }
            .flowOn(dispatchers.default)

    override fun observeActivity(id: Long): Flow<Activity?> =
        dao.observe(id).distinctUntilChanged().map { it?.toDomain(bsConverter) }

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
            live = null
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

    // Everything addPoint needs from the last write so a new point costs two database writes
    // and no reads. Every writer of an activity row lives in this class and runs under writeMutex
    // so the copy is dropped whenever something else changes the row
    private class LiveState(
        var activity: ActivityEntity,
        var lastLatitude: Double?,
        var lastLongitude: Double?,
        var lastTime: Long,
        var lastAltitude: Double?,
        var elevationAnchor: Double?
    )

    private var live: LiveState? = null

    private suspend fun liveStateFor(id: Long): LiveState? {
        live?.let { if (it.activity.id == id) return it }
        val activity = dao.get(id) ?: return null
        val last = dao.getLastPoint(id)
        return LiveState(
            activity = activity,
            lastLatitude = last?.latitude,
            lastLongitude = last?.longitude,
            lastTime = last?.timestamp ?: 0L,
            lastAltitude = last?.altitude,
            elevationAnchor = last?.altitude
        ).also { live = it }
    }

    override suspend fun addPoint(id: Long, point: RoutePoint) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                val state = liveStateFor(id) ?: return@withContext
                val activity = state.activity
                // Points that arrive while paused or after the end are dropped
                if (activity.endTime != null || activity.pausedAt != null) return@withContext

                val smoothedAltitude = smoothAltitude(state.lastAltitude, point.altitude)

                var distance = activity.distanceMeters
                var moving = activity.movingTimeMillis
                var gain = activity.elevationGainMeters
                var maxSpeed = activity.maxSpeedMps

                val lastLat = state.lastLatitude
                val lastLon = state.lastLongitude
                if (lastLat != null && lastLon != null) {
                    val dt = point.timestamp - state.lastTime
                    if (dt <= 0L) return@withContext

                    val meters = GeoMath.distanceMeters(lastLat, lastLon, point.latitude, point.longitude)
                    // A real hole in the route means the new point only becomes the anchor
                    // A long silence with almost no movement is a rest and the walk simply goes on
                    if (!RouteGap.isBreak(dt, meters)) {
                        // Moves inside the fix accuracy are GPS noise and the anchor stays put
                        // so a real slow walk still adds up
                        val noise = max(
                            Constants.MIN_ROUTE_STEP_METERS,
                            (point.accuracyMeters ?: 0f) * Constants.ACCURACY_NOISE_FACTOR.toDouble()
                        )
                        if (meters < noise) return@withContext
                        val speed = meters / (dt / 1000.0)
                        // A huge jump is a bad GPS fix
                        if (speed > Constants.MAX_PLAUSIBLE_SPEED_MPS) return@withContext

                        distance += meters
                        if (speed >= Constants.MOVING_MIN_SPEED_MPS) moving += dt
                        maxSpeed = max(maxSpeed, point.speedMps ?: speed)
                        gain += climbSince(state, smoothedAltitude)
                    } else {
                        // The climb restarts from the new position
                        state.elevationAnchor = smoothedAltitude
                    }
                } else {
                    state.elevationAnchor = smoothedAltitude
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
                val updated = activity.copy(
                    distanceMeters = distance,
                    movingTimeMillis = moving,
                    elevationGainMeters = gain,
                    maxSpeedMps = maxSpeed
                )
                dao.update(updated)

                state.activity = updated
                state.lastLatitude = point.latitude
                state.lastLongitude = point.longitude
                state.lastTime = point.timestamp
                state.lastAltitude = smoothedAltitude
            }
        }
    }

    // GPS altitude jitters by a few meters even when standing still. A climb only counts once
    // the height has moved away from the anchor by more than the noise size. A drop of the
    // same size lowers the anchor so the next climb is measured from the new low point
    private fun climbSince(state: LiveState, altitude: Double?): Double {
        if (altitude == null) return 0.0
        val anchor = state.elevationAnchor
        if (anchor == null) {
            state.elevationAnchor = altitude
            return 0.0
        }
        val change = altitude - anchor
        return when {
            change >= Constants.ELEVATION_NOISE_METERS -> {
                state.elevationAnchor = altitude
                change
            }
            change <= -Constants.ELEVATION_NOISE_METERS -> {
                state.elevationAnchor = altitude
                0.0
            }
            else -> 0.0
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
                live = null
                val activity = dao.get(id) ?: return@withContext
                if (activity.endTime != null || activity.pausedAt != null) return@withContext
                dao.update(activity.copy(pausedAt = dateProvider.nowMillis()))
            }
        }
    }

    override suspend fun resume(id: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                live = null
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

    override suspend fun resumeAfterInterruption(id: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                live = null
                val activity = dao.get(id) ?: return@withContext
                if (activity.endTime != null) return@withContext
                val now = dateProvider.nowMillis()
                // Paused already means the pause clock is running. Otherwise the time since the
                // last point is counted as paused so the timer does not include the lost minutes
                val silentSince = activity.pausedAt
                    ?: (dao.getLastPoint(id)?.timestamp ?: activity.startTime)
                val silent = (now - silentSince).coerceAtLeast(0L)
                dao.update(
                    activity.copy(
                        pausedAt = null,
                        pausedTotalMillis = activity.pausedTotalMillis + silent
                    )
                )
            }
        }
    }

    override suspend fun finish(id: Long, weightKg: Int, endTimeOverride: Long?): Boolean {
        return writeMutex.withLock {
            withContext(dispatchers.io) {
                live = null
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
                live = null
                val activity = dao.get(id) ?: return@withContext
                dao.update(activity.copy(title = title.trim()))
            }
        }
    }

    override suspend fun delete(id: Long) {
        writeMutex.withLock {
            withContext(dispatchers.io) {
                live = null
                dao.delete(id)
            }
        }
    }
}
