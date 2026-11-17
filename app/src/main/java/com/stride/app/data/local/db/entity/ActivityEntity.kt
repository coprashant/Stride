package com.stride.app.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// The table name stays the same as in version 1 so the migration only adds columns
@Entity(tableName = "walk_sessions")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long?,
    val distanceMeters: Double,
    val adDate: String,
    val bsDate: String,
    val type: String,
    val title: String,
    val pausedAt: Long?,
    val pausedTotalMillis: Long,
    val movingTimeMillis: Long,
    val elevationGainMeters: Double,
    val maxSpeedMps: Double,
    val caloriesKcal: Int
)
