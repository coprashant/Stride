package com.stride.app.domain.model

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val altitude: Double? = null,
    val speedMps: Double? = null,
    val accuracyMeters: Float? = null
)
