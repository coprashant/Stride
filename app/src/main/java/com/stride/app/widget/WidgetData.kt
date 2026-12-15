package com.stride.app.widget

import android.content.Context
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.domain.logic.StreakCalculator
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.repository.StepRepository
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.primaryDay
import com.stride.app.ui.format.primaryMedium
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.Locale
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun stepRepository(): StepRepository
    fun preferences(): StridePreferences
    fun dateProvider(): AdDateProvider
}

data class WidgetDay(
    val steps: Int,
    val label: String
)

data class WidgetData(
    val steps: Int,
    val goal: Int,
    val distanceMeters: Double,
    val calories: Int,
    val streak: Int,
    val week: List<WidgetDay>,
    val settings: AppSettings,
    val dateText: String
) {
    val progress: Float get() = (steps.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
}

// The widget reads saved data directly so it keeps working without a network
object WidgetDataLoader {

    suspend fun load(context: Context, locale: Locale, includeWeek: Boolean = true): WidgetData {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val settings = entry.preferences().currentSettings()
        val stepRepository = entry.stepRepository()
        val today = stepRepository.observeToday().first()
        // History is only read when the widget shows the streak and the week
        val streak = if (includeWeek) {
            StreakCalculator.calculate(stepRepository.observeHistory().first(), entry.dateProvider().today()).current
        } else {
            0
        }
        val recentDays = if (includeWeek) stepRepository.observeLastDays(7).first() else emptyList()

        return WidgetData(
            steps = today.steps,
            goal = today.goal,
            distanceMeters = FitnessEstimator.distanceMeters(today.steps, settings.profile),
            calories = FitnessEstimator.calories(today.steps, settings.profile),
            streak = streak,
            week = recentDays.map { day ->
                WidgetDay(
                    steps = day.steps,
                    label = Formatters.number(day.date.primaryDay(settings.calendarMode))
                )
            },
            settings = settings,
            dateText = today.date.primaryMedium(settings.calendarMode, locale)
        )
    }
}
