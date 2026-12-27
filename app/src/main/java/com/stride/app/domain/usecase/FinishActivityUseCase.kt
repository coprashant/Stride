package com.stride.app.domain.usecase

import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.HealthSyncTrigger
import com.stride.app.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class FinishActivityUseCase @Inject constructor(
    private val activityRepository: ActivityRepository,
    private val settingsRepository: SettingsRepository,
    private val dateProvider: AdDateProvider,
    private val healthSyncTrigger: HealthSyncTrigger
) {
    // Returns the saved activity id or null when nothing was saved
    suspend operator fun invoke(): Long? {
        val active = activityRepository.getActive() ?: return null
        val weight = settingsRepository.profile.first().weightKg
        val saved = activityRepository.finish(active.id, weight)
        if (saved) healthSyncTrigger.syncSoonIfEnabled()
        return if (saved) active.id else null
    }

    // Saves an interrupted recording as it was when the last point arrived
    suspend fun finishInterrupted(): Long? {
        val active = activityRepository.getActive() ?: return null
        val weight = settingsRepository.profile.first().weightKg
        val end = activityRepository.getLastPointTime(active.id) ?: active.startTime
        val saved = activityRepository.finish(active.id, weight, end)
        if (saved) healthSyncTrigger.syncSoonIfEnabled()
        return if (saved) active.id else null
    }

    // Closes an open activity that was idle for many hours
    // Idle time counts from the last point or the pause and not from the start
    suspend fun closeStale() {
        val active = activityRepository.getActive() ?: return
        val lastPoint = activityRepository.getLastPointTime(active.id) ?: active.startTime
        val lastSeen = maxOf(lastPoint, active.pausedAt ?: 0L)
        if (dateProvider.nowMillis() - lastSeen < Constants.MAX_WALK_AGE_MILLIS) return
        val weight = settingsRepository.profile.first().weightKg
        if (activityRepository.finish(active.id, weight, lastPoint)) healthSyncTrigger.syncSoonIfEnabled()
    }
}
