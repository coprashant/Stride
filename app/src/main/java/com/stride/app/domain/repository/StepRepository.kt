package com.stride.app.domain.repository

import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.IntradayStepBucket
import kotlinx.coroutines.flow.Flow

interface StepRepository {
    fun observeToday(): Flow<DailySteps>
    fun observeTodayBuckets(): Flow<List<IntradayStepBucket>>

    // Returns one item per day ending today and missing days are filled with zero
    fun observeLastDays(days: Int): Flow<List<DailySteps>>

    // Every saved day from oldest to newest
    fun observeHistory(): Flow<List<DailySteps>>

    suspend fun recordSensorReading(rawCounter: Long)

    suspend fun ensureTodayRow()
}
