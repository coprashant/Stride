package com.stride.app.core

object Constants {
    const val STEP_CHANNEL_ID = "stride_step_tracking"
    const val ROUTE_CHANNEL_ID = "stride_route_tracking"
    const val STEP_NOTIFICATION_ID = 1001
    const val ROUTE_NOTIFICATION_ID = 1002

    const val ROLLOVER_PERIODIC_WORK = "stride_day_rollover_periodic"
    const val ROLLOVER_ONCE_WORK = "stride_day_rollover_once"
    const val HEALTH_SYNC_PERIODIC_WORK = "stride_health_sync_periodic"
    const val HEALTH_SYNC_ONCE_WORK = "stride_health_sync_once"

    const val DEFAULT_GOAL = 10_000
    const val MIN_GOAL = 1_000
    const val MAX_GOAL = 100_000

    const val DEFAULT_HEIGHT_CM = 170
    const val MIN_HEIGHT_CM = 100
    const val MAX_HEIGHT_CM = 250

    const val DEFAULT_WEIGHT_KG = 65
    const val MIN_WEIGHT_KG = 20
    const val MAX_WEIGHT_KG = 300

    const val GOAL_CHANNEL_ID = "stride_goals"
    const val GOAL_NOTIFICATION_ID = 1003

    const val MAX_WALK_AGE_MILLIS = 12L * 60L * 60L * 1000L
    const val MIN_ROUTE_STEP_METERS = 3.0
    // Share of the fix accuracy that counts as noise
    const val ACCURACY_NOISE_FACTOR = 0.5
    const val MAX_LOCATION_ACCURACY_METERS = 30f
    const val MAX_POINT_GAP_MILLIS = 30_000L

    // After a long silence a point within this distance still belongs to the same stretch
    // because a rest stops location updates. Farther away means the signal or the app was lost
    const val REST_DRIFT_METERS = 40.0

    // Altitude changes smaller than this are treated as GPS noise when adding up the climb
    const val ELEVATION_NOISE_METERS = 3.0

    // Ongoing notifications are redrawn at most this often
    const val NOTIFY_MIN_INTERVAL_MILLIS = 3_000L
    const val MAX_PLAUSIBLE_SPEED_MPS = 25.0
    const val MOVING_MIN_SPEED_MPS = 0.4
    const val MIN_SAVE_DISTANCE_METERS = 50.0
    const val ALTITUDE_SMOOTHING = 0.2

    // Background stop reminders
    const val KILL_WINDOW_MILLIS = 7L * 24L * 60L * 60L * 1000L
    const val NUDGE_KILLS_THRESHOLD = 2
    const val NUDGE_SNOOZE_SUGGEST_MILLIS = 3L * 24L * 60L * 60L * 1000L
    const val NUDGE_SNOOZE_URGENT_MILLIS = 24L * 60L * 60L * 1000L
    const val NUDGE_MIN_INSTALL_DAYS = 1L
}
