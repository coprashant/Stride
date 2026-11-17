package com.stride.app.domain.model

enum class ActivityType {
    WALK,
    RUN,
    RIDE,
    HIKE;

    // Rides show speed and the other types show pace
    val usesPace: Boolean get() = this != RIDE

    companion object {
        fun fromName(name: String): ActivityType = entries.firstOrNull { it.name == name } ?: WALK
    }
}
