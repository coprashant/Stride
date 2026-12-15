package com.stride.app.data.local.db.entity

import androidx.room.Entity

@Entity(
    tableName = "intraday_step_buckets",
    primaryKeys = ["adDate", "startHour"]
)
data class IntradayStepBucketEntity(
    val adDate: String,
    val startHour: Int,
    val steps: Long
)
