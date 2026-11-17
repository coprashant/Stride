package com.stride.app.ui.record

import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.RoutePoint

data class RecordUiState(
    val selectedType: ActivityType = ActivityType.WALK,
    val activity: Activity? = null,
    val points: List<RoutePoint> = emptyList(),
    val elapsedMillis: Long = 0L
) {
    val isRecording: Boolean get() = activity != null

    val isPaused: Boolean get() = activity?.isPaused == true
}

sealed interface RecordEvent {
    data class Saved(val activityId: Long) : RecordEvent
    data object Discarded : RecordEvent
    data object StartFailed : RecordEvent
}
