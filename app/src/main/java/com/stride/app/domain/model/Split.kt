package com.stride.app.domain.model

data class Split(
    val index: Int,
    val distanceMeters: Double,
    val durationMillis: Long
) {
    val paceSecPerKm: Double?
        get() = if (distanceMeters > 0.0) (durationMillis / 1000.0) / (distanceMeters / 1000.0) else null
}

data class ElevationSample(
    val distanceMeters: Double,
    val altitudeMeters: Double
)
