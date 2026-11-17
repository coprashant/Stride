package com.stride.app.domain.usecase

import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.repository.ActivityRepository
import javax.inject.Inject

data class StartResult(val id: Long, val created: Boolean)

class StartActivityUseCase @Inject constructor(
    private val activityRepository: ActivityRepository
) {
    // Only one activity can be recorded at a time so an open one is reused
    suspend operator fun invoke(type: ActivityType): StartResult {
        val active = activityRepository.getActive()
        if (active != null) return StartResult(active.id, created = false)
        return StartResult(activityRepository.start(type), created = true)
    }
}
