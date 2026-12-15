package com.stride.app.service

import android.app.NotificationManager
import android.content.Context
import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.domain.logic.StreakCalculator
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.repository.StepRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

// Notify once daily on goal completion
@Singleton
class GoalNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: StridePreferences,
    private val notificationFactory: NotificationFactory,
    private val stepRepository: StepRepository,
    private val dateProvider: AdDateProvider
) {
    suspend fun onProgress(today: DailySteps, streak: Int = 0) {
        if (today.goal <= 0 || today.steps < today.goal) return
        if (!preferences.currentSettings().goalAlert) return
        val dayKey = today.date.adText
        if (preferences.goalNotifiedDate() == dayKey) return
        preferences.setGoalNotifiedDate(dayKey)

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        // The streak is worked out here once a day because the caller does not pass it
        val days = if (streak > 0) streak else currentStreak()
        manager.notify(
            Constants.GOAL_NOTIFICATION_ID,
            notificationFactory.buildGoalNotification(today.steps, days)
        )
    }

    private suspend fun currentStreak(): Int = try {
        StreakCalculator.calculate(stepRepository.observeHistory().first(), dateProvider.today()).current
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        0
    }
}
