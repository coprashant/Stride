package com.stride.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.data.local.db.entity.RoutePointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {

    @Insert
    suspend fun insert(activity: ActivityEntity): Long

    @Update
    suspend fun update(activity: ActivityEntity)

    @Query("DELETE FROM walk_sessions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM walk_sessions WHERE id = :id")
    suspend fun get(id: Long): ActivityEntity?

    @Query("SELECT * FROM walk_sessions WHERE id = :id")
    fun observe(id: Long): Flow<ActivityEntity?>

    @Query("SELECT * FROM walk_sessions WHERE endTime IS NULL ORDER BY startTime DESC LIMIT 1")
    suspend fun getActive(): ActivityEntity?

    @Query("SELECT * FROM walk_sessions WHERE endTime IS NULL ORDER BY startTime DESC LIMIT 1")
    fun observeActive(): Flow<ActivityEntity?>

    @Query("SELECT * FROM walk_sessions WHERE endTime IS NOT NULL ORDER BY startTime DESC")
    fun observeFinished(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM walk_sessions WHERE endTime IS NOT NULL AND startTime >= :startTime ORDER BY startTime ASC")
    suspend fun finishedSince(startTime: Long): List<ActivityEntity>

    @Query("SELECT startTime FROM walk_sessions WHERE endTime IS NOT NULL")
    suspend fun finishedStartTimes(): List<Long>

    @Insert
    suspend fun insertPoint(point: RoutePointEntity)

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observePoints(sessionId: Long): Flow<List<RoutePointEntity>>

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getPoints(sessionId: Long): List<RoutePointEntity>

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastPoint(sessionId: Long): RoutePointEntity?

    // The calls below are plain blocking calls because backup runs them inside one transaction
    // on a background thread
    @Query("SELECT * FROM walk_sessions WHERE endTime IS NOT NULL ORDER BY startTime ASC")
    fun finishedForBackup(): List<ActivityEntity>

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun pointsForBackup(sessionId: Long): List<RoutePointEntity>

    @Query("SELECT id FROM walk_sessions WHERE startTime = :startTime LIMIT 1")
    fun idByStartTime(startTime: Long): Long?

    @Insert
    fun insertForBackup(activity: ActivityEntity): Long

    @Insert
    fun insertPointsForBackup(points: List<RoutePointEntity>)
}
