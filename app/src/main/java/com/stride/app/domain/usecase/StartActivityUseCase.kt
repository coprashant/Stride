package com.stride.app.domain.usecase

import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.repository.ActivityRepository
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class StartResult(val id: Long, val created: Boolean)

class StartActivityUseCase @Inject constructor(
    private val activityRepository: ActivityRepository
) {
    // Only one activity can be recorded at a time so an open one is reused
    // The lock makes check and create one step so a double tap cannot open two
    suspend operator fun invoke(type: ActivityType): StartResult = startLock.withLock {
        val active = activityRepository.getActive()
        if (active != null) return@withLock StartResult(active.id, created = false)
        StartResult(activityRepository.start(type), created = true)
    }

    private companion object {
        val startLock = Mutex()
    }
}
