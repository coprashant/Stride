package com.stride.app.domain.model

// Saved facts about how well the step service survives in the background
data class ServiceHealth(
    val killCount: Int = 0,
    val killWindowStart: Long = 0L,
    val lastKillAt: Long = 0L,
    val snoozeUntil: Long = 0L,
    val hidden: Boolean = false
) {
    // Stops counted only inside the recent window
    fun recentKills(now: Long, windowMillis: Long): Int =
        if (killWindowStart > 0L && now - killWindowStart <= windowMillis) killCount else 0
}
