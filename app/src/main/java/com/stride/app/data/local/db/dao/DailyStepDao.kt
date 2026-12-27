package com.stride.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.stride.app.data.local.db.entity.DailyStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyStepDao {

    @Upsert
    suspend fun upsert(entity: DailyStepEntity)

    @Query("SELECT * FROM daily_steps WHERE adDate = :adDate")
    suspend fun getDay(adDate: String): DailyStepEntity?

    @Query("SELECT * FROM daily_steps WHERE adDate = :adDate")
    fun observeDay(adDate: String): Flow<DailyStepEntity?>

    @Query("SELECT * FROM daily_steps ORDER BY adDate ASC")
    fun observeAll(): Flow<List<DailyStepEntity>>

    // Blocking calls used by backup inside one transaction on a background thread
    @Query("SELECT * FROM daily_steps ORDER BY adDate ASC")
    fun allForBackup(): List<DailyStepEntity>

    @Query("SELECT * FROM daily_steps WHERE adDate = :adDate")
    fun dayForBackup(adDate: String): DailyStepEntity?

    @Upsert
    fun upsertForBackup(entity: DailyStepEntity)

    @Query("SELECT * FROM daily_steps WHERE adDate >= :from AND adDate <= :to ORDER BY adDate ASC")
    suspend fun getRange(from: String, to: String): List<DailyStepEntity>

    @Query("SELECT * FROM daily_steps WHERE adDate >= :from AND adDate <= :to ORDER BY adDate ASC")
    fun observeRange(from: String, to: String): Flow<List<DailyStepEntity>>
}
