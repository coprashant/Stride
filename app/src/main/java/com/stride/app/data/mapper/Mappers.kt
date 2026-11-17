package com.stride.app.data.mapper

import com.stride.app.core.date.BsDateConverter
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.data.local.db.entity.DailyStepEntity
import com.stride.app.data.local.db.entity.RoutePointEntity
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.RoutePoint
import java.time.LocalDate

fun DailyStepEntity.toDomain(converter: BsDateConverter): DailySteps = DailySteps(
    date = converter.toDualDate(LocalDate.parse(adDate)),
    steps = steps,
    goal = goal
)

fun ActivityEntity.toDomain(converter: BsDateConverter): Activity = Activity(
    id = id,
    type = ActivityType.fromName(type),
    title = title,
    startTime = startTime,
    endTime = endTime,
    pausedAt = pausedAt,
    pausedTotalMillis = pausedTotalMillis,
    distanceMeters = distanceMeters,
    movingTimeMillis = movingTimeMillis,
    elevationGainMeters = elevationGainMeters,
    maxSpeedMps = maxSpeedMps,
    caloriesKcal = caloriesKcal,
    date = converter.toDualDate(LocalDate.parse(adDate))
)

fun RoutePointEntity.toDomain(): RoutePoint = RoutePoint(
    latitude = latitude,
    longitude = longitude,
    timestamp = timestamp,
    altitude = altitude,
    speedMps = speed
)
