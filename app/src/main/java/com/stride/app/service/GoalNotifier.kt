package com.stride.app.service

import android.app.NotificationManager
import android.content.Context
import com.stride.app.core.Constants
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.domain.model.DailySteps
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Notify once daily on goal completion
@Singleton
class GoalNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: StridePreferences,
    private val notificationFactory: NotificationFactory
) {
    suspend fun onProgress(today: DailySteps, streak: Int = 0) {
        if (today.goal <= 0 || today.steps < today.goal) return
        if (!preferences.currentSettings().goalAlert) return
        val dayKey = today.date.adText
        if (preferences.goalNotifiedDate() == dayKey) return
        preferences.setGoalNotifiedDate(dayKey)

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            Constants.GOAL_NOTIFICATION_ID,
            notificationFactory.buildGoalNotification(today.steps, streak)
        )
    }
}