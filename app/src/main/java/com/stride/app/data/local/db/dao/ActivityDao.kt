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

    @Insert
    suspend fun insertPoint(point: RoutePointEntity)

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observePoints(sessionId: Long): Flow<List<RoutePointEntity>>

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getPoints(sessionId: Long): List<RoutePointEntity>

    @Query("SELECT * FROM route_points WHERE sessionId = :sessionId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastPoint(sessionId: Long): RoutePointEntity?
}
