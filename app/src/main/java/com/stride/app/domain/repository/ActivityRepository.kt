package com.stride.app.domain.repository

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.RoutePoint
import kotlinx.coroutines.flow.Flow

interface ActivityRepository {
    fun observeActive(): Flow<Activity?>

    fun observeFinished(): Flow<List<Activity>>

    fun observeActivity(id: Long): Flow<Activity?>

    fun observePoints(id: Long): Flow<List<RoutePoint>>

    suspend fun getActive(): Activity?

    suspend fun getActivity(id: Long): Activity?

    suspend fun getPoints(id: Long): List<RoutePoint>

    suspend fun getLastPointTime(id: Long): Long?

    suspend fun start(type: ActivityType): Long

    suspend fun addPoint(id: Long, point: RoutePoint)

    suspend fun pause(id: Long)

    suspend fun resume(id: Long)

    // Continues a recording that was cut short by the phone. The silent time counts as paused
    suspend fun resumeAfterInterruption(id: Long)

    // Returns true when saved and false when the activity was too short and removed
    suspend fun finish(id: Long, weightKg: Int, endTimeOverride: Long? = null): Boolean

    suspend fun rename(id: Long, title: String)

    suspend fun delete(id: Long)
}
