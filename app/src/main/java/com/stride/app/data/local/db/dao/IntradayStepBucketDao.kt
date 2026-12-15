package com.stride.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.stride.app.data.local.db.entity.IntradayStepBucketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IntradayStepBucketDao {

    @Query("SELECT EXISTS(SELECT 1 FROM intraday_step_buckets)")
    suspend fun hasAnyBuckets(): Boolean

    @Query(
        """
        INSERT INTO intraday_step_buckets (adDate, startHour, steps)
        VALUES (:adDate, :startHour, :steps)
        ON CONFLICT(adDate, startHour) DO UPDATE SET
            steps = intraday_step_buckets.steps + excluded.steps
        """
    )
    suspend fun recordBucket(
        adDate: String,
        startHour: Int,
        steps: Long
    )

    @Query("SELECT * FROM intraday_step_buckets WHERE adDate = :adDate ORDER BY startHour ASC")
    fun observeDay(adDate: String): Flow<List<IntradayStepBucketEntity>>
}
