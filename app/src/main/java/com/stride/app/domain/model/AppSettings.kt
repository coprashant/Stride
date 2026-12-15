package com.stride.app.domain.model

import com.stride.app.core.Constants
import java.time.DayOfWeek

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AccentColor { TEAL, BLUE, PURPLE, ORANGE, ROSE, GREEN }

enum class AppFont { STRIDE, SYSTEM }

enum class DashboardMetric { DISTANCE, CALORIES, REMAINING }

enum class TodayMetricsDefaultView { LAST_7_DAYS, STEPS_TODAY }

enum class MapStyle { STANDARD, TOPOGRAPHIC }

// Every option the user can change in the settings page
data class AppSettings(
    val displayName: String = "",
    val goal: Int = Constants.DEFAULT_GOAL,
    val heightCm: Int = Constants.DEFAULT_HEIGHT_CM,
    val weightKg: Int = Constants.DEFAULT_WEIGHT_KG,
    val units: UnitSystem = UnitSystem.METRIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val accent: AccentColor = AccentColor.TEAL,
    val amoled: Boolean = false,
    val font: AppFont = AppFont.STRIDE,
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val dashboardMetricOrder: List<DashboardMetric> = DashboardMetric.entries.toList(),
    val dashboardVisibleMetrics: Set<DashboardMetric> = DashboardMetric.entries.toSet(),
    val todayMetricsDefaultView: TodayMetricsDefaultView = TodayMetricsDefaultView.STEPS_TODAY,
    val calendarMode: CalendarMode = CalendarMode.BS,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    val defaultActivity: ActivityType = ActivityType.WALK,
    val keepScreenOn: Boolean = true,
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val darkMap: Boolean = false,
    val goalAlert: Boolean = true,
    // False only until the welcome flow is finished or skipped
    val onboardingDone: Boolean = true
) {
    val profile: UserProfile get() = UserProfile(heightCm = heightCm, weightKg = weightKg)
}
