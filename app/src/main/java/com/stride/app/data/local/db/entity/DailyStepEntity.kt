package com.stride.app.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_steps")
data class DailyStepEntity(
    // AD date in year month day order
    @PrimaryKey val adDate: String,
    // BS date in year month day order or empty when outside the table range
    val bsDate: String,
    val steps: Int,
    val goal: Int,
    val updatedAt: Long
)
