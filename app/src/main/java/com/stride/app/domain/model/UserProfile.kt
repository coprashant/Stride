package com.stride.app.domain.model

import com.stride.app.core.Constants

data class UserProfile(
    val heightCm: Int = Constants.DEFAULT_HEIGHT_CM,
    val weightKg: Int = Constants.DEFAULT_WEIGHT_KG
) {
    // Common estimate where stride length is about 41 point 5 percent of height
    val strideLengthMeters: Double get() = heightCm * 0.415 / 100.0
}
