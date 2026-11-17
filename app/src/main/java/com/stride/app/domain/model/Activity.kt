package com.stride.app.domain.model

// One recorded activity such as a walk or a run
data class Activity(
    val id: Long,
    val type: ActivityType,
    val title: String,
    val startTime: Long,
    val endTime: Long?,
    val pausedAt: Long?,
    val pausedTotalMillis: Long,
    val distanceMeters: Double,
    val movingTimeMillis: Long,
    val elevationGainMeters: Double,
    val maxSpeedMps: Double,
    val caloriesKcal: Int,
    val date: DualDate
) {
    val isActive: Boolean get() = endTime == null

    val isPaused: Boolean get() = endTime == null && pausedAt != null

    // Wall clock time without paused periods
    fun elapsedMillis(nowMillis: Long): Long {
        val end = endTime ?: (pausedAt ?: nowMillis)
        return (end - startTime - pausedTotalMillis).coerceAtLeast(0L)
    }

    val avgSpeedMps: Double
        get() = if (movingTimeMillis > 0L) distanceMeters / (movingTimeMillis / 1000.0) else 0.0

    val avgPaceSecPerKm: Double?
        get() = if (distanceMeters >= 1.0 && movingTimeMillis > 0L) {
            (movingTimeMillis / 1000.0) / (distanceMeters / 1000.0)
        } else {
            null
        }
}
