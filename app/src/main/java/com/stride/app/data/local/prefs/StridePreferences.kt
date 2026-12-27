package com.stride.app.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.stride.app.core.Constants
import com.stride.app.core.health.HealthSyncState
import com.stride.app.core.math.StepState
import com.stride.app.di.DataStoreModule
import com.stride.app.domain.model.AccentColor
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.AppFont
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DashboardMetric
import com.stride.app.domain.model.MapStyle
import com.stride.app.domain.model.ServiceHealth
import com.stride.app.domain.model.StepSensorSource
import com.stride.app.domain.model.ThemeMode
import com.stride.app.domain.model.TodayMetricsDefaultView
import com.stride.app.domain.model.UnitSystem
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

@Singleton
class StridePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @Named(DataStoreModule.STEP_STATE_STORE) private val stepStore: DataStore<Preferences>
) {
    private object Keys {
        val STATE_DATE = stringPreferencesKey("state_date")
        val BASELINE = longPreferencesKey("baseline")
        val LAST_RAW = longPreferencesKey("last_raw")
        val STEPS = longPreferencesKey("steps")
        val LAST_AT = longPreferencesKey("last_at")
        val BOOT_COUNT = intPreferencesKey("boot_count")
        val SENSOR_SOURCE = stringPreferencesKey("sensor_source")
        val RESET_CANDIDATE_RAW = longPreferencesKey("reset_candidate_raw")
        val LAST_COUNTER_RAW = longPreferencesKey("last_counter_raw")
        val LAST_COUNTER_BOOT_COUNT = intPreferencesKey("last_counter_boot_count")
        val FALLBACK_STEPS_SINCE_COUNTER = longPreferencesKey("fallback_steps_since_counter")
        val GOAL = intPreferencesKey("goal")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val WEIGHT_KG = intPreferencesKey("weight_kg")
        val UNITS = stringPreferencesKey("units")
        val GOAL_NOTIFIED_DATE = stringPreferencesKey("goal_notified_date")
        val NAME = stringPreferencesKey("display_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT = stringPreferencesKey("accent")
        val AMOLED = booleanPreferencesKey("amoled")
        val FONT = stringPreferencesKey("font")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val DASHBOARD_METRIC_ORDER = stringPreferencesKey("dashboard_metric_order")
        val DASHBOARD_VISIBLE_METRICS = stringPreferencesKey("dashboard_visible_metrics")
        val TODAY_METRICS_DEFAULT_VIEW = stringPreferencesKey("today_metrics_default_view")
        val CALENDAR_MODE = stringPreferencesKey("calendar_mode")
        val FIRST_DAY = stringPreferencesKey("first_day_of_week")
        val DEFAULT_ACTIVITY = stringPreferencesKey("default_activity")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val MAP_STYLE = stringPreferencesKey("map_style")
        val DARK_MAP = booleanPreferencesKey("dark_map")
        val GOAL_ALERT = booleanPreferencesKey("goal_alert")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val SVC_RUNNING = booleanPreferencesKey("svc_running")
        val SVC_BOOT = intPreferencesKey("svc_boot_count")
        val SVC_BUILD = longPreferencesKey("svc_build_time")
        val KILL_COUNT = intPreferencesKey("kill_count")
        val KILL_WINDOW_START = longPreferencesKey("kill_window_start")
        val KILL_LAST = longPreferencesKey("kill_last")
        val NUDGE_SNOOZE_UNTIL = longPreferencesKey("nudge_snooze_until")
        val NUDGE_HIDDEN = booleanPreferencesKey("nudge_hidden")
        val STREAK_CELEBRATED_DATE = stringPreferencesKey("streak_celebrated_date")
        val STEP_MIGRATED = booleanPreferencesKey("step_state_migrated")
        val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")
        val HEALTH_SYNC_STATE = stringPreferencesKey("health_sync_state")
    }

    // A read error repeats the last good values so settings never fall back to defaults
    @Volatile
    private var lastGood: Preferences? = null

    private val safeData: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(lastGood ?: emptyPreferences()) else throw error
        }
        .onEach { lastGood = it }

    private val safeStepData: Flow<Preferences> = stepStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val settings: Flow<AppSettings> = safeData.map { it.toSettings() }.distinctUntilChanged()

    val goal: Flow<Int> = settings.map { it.goal }.distinctUntilChanged()

    suspend fun currentGoal(): Int = goal.first()

    suspend fun currentSettings(): AppSettings = settings.first()

    // Reads the old settings and writes the new ones in one atomic edit
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toSettings())
            prefs[Keys.NAME] = updated.displayName
            prefs[Keys.GOAL] = updated.goal
            prefs[Keys.HEIGHT_CM] = updated.heightCm
            prefs[Keys.WEIGHT_KG] = updated.weightKg
            prefs[Keys.UNITS] = updated.units.name
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = updated.dynamicColor
            prefs[Keys.ACCENT] = updated.accent.name
            prefs[Keys.AMOLED] = updated.amoled
            prefs[Keys.FONT] = updated.font.name
            prefs[Keys.LARGE_TEXT] = updated.largeText
            prefs[Keys.HIGH_CONTRAST] = updated.highContrast
            prefs[Keys.DASHBOARD_METRIC_ORDER] = normalizeMetricOrder(updated.dashboardMetricOrder)
                .joinToString(",") { it.name }
            prefs[Keys.DASHBOARD_VISIBLE_METRICS] = DashboardMetric.entries
                .filter { it in updated.dashboardVisibleMetrics }
                .joinToString(",") { it.name }
            prefs[Keys.TODAY_METRICS_DEFAULT_VIEW] = updated.todayMetricsDefaultView.name
            prefs[Keys.CALENDAR_MODE] = updated.calendarMode.name
            prefs[Keys.FIRST_DAY] = updated.firstDayOfWeek.name
            prefs[Keys.DEFAULT_ACTIVITY] = updated.defaultActivity.name
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.MAP_STYLE] = updated.mapStyle.name
            prefs[Keys.DARK_MAP] = updated.darkMap
            prefs[Keys.GOAL_ALERT] = updated.goalAlert
            prefs[Keys.ONBOARDED] = updated.onboardingDone
        }
    }

    // Health of the step service and the reminder choices of the user
    val serviceHealth: Flow<ServiceHealth> = safeData.map { it.toServiceHealth() }.distinctUntilChanged()

    // Returns true when the previous run of the service ended without a clean stop
    // A reboot or an app update is a normal reason for that so those are not counted
    suspend fun onServiceStarted(bootCount: Int, buildTime: Long, now: Long): Boolean {
        var died = false
        dataStore.edit { prefs ->
            val wasRunning = prefs[Keys.SVC_RUNNING] == true
            // An unknown boot count never counts as a kill
            val sameBoot = bootCount >= 0 && prefs[Keys.SVC_BOOT] == bootCount
            val sameBuild = prefs[Keys.SVC_BUILD] == buildTime
            if (wasRunning && sameBoot && sameBuild) {
                died = true
                val start = prefs[Keys.KILL_WINDOW_START] ?: 0L
                val inWindow = start > 0L && now - start <= Constants.KILL_WINDOW_MILLIS
                prefs[Keys.KILL_COUNT] = if (inWindow) (prefs[Keys.KILL_COUNT] ?: 0) + 1 else 1
                if (!inWindow) prefs[Keys.KILL_WINDOW_START] = now
                prefs[Keys.KILL_LAST] = now
            }
            prefs[Keys.SVC_RUNNING] = true
            prefs[Keys.SVC_BOOT] = bootCount
            prefs[Keys.SVC_BUILD] = buildTime
        }
        return died
    }

    suspend fun onServiceStopped() {
        dataStore.edit { it[Keys.SVC_RUNNING] = false }
    }

    suspend fun snoozeNudge(untilMillis: Long) {
        dataStore.edit { it[Keys.NUDGE_SNOOZE_UNTIL] = untilMillis }
    }

    suspend fun hideNudge() {
        dataStore.edit { it[Keys.NUDGE_HIDDEN] = true }
    }

    // Called when the user says the phone is set up so old stops no longer count
    suspend fun resetServiceHealth() {
        dataStore.edit { prefs ->
            prefs[Keys.KILL_COUNT] = 0
            prefs[Keys.KILL_WINDOW_START] = 0L
            prefs[Keys.NUDGE_HIDDEN] = true
            prefs.remove(Keys.NUDGE_SNOOZE_UNTIL)
        }
    }

    // Health Connect sync is off until the user turns it on
    val healthConnectEnabled: Flow<Boolean> = safeData
        .map { it[Keys.HEALTH_CONNECT_ENABLED] == true }
        .distinctUntilChanged()

    suspend fun isHealthConnectEnabled(): Boolean = healthConnectEnabled.first()

    // Turning sync off forgets what was written so a later start writes everything again
    suspend fun setHealthConnectEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HEALTH_CONNECT_ENABLED] = enabled
            if (!enabled) prefs.remove(Keys.HEALTH_SYNC_STATE)
        }
    }

    suspend fun healthSyncState(): HealthSyncState =
        HealthSyncState.decode(safeData.first()[Keys.HEALTH_SYNC_STATE])

    // Skipped when sync was turned off while a run was still going
    suspend fun saveHealthSyncState(state: HealthSyncState) {
        dataStore.edit { prefs ->
            if (prefs[Keys.HEALTH_CONNECT_ENABLED] == true) {
                prefs[Keys.HEALTH_SYNC_STATE] = state.encode()
            }
        }
    }

    suspend fun goalNotifiedDate(): String? = safeData.first()[Keys.GOAL_NOTIFIED_DATE]

    suspend fun setGoalNotifiedDate(date: String) {
        dataStore.edit { it[Keys.GOAL_NOTIFIED_DATE] = date }
    }

    // Day whose streak celebration was already shown
    val streakCelebratedDate: Flow<String?> = safeData
        .map { it[Keys.STREAK_CELEBRATED_DATE] }
        .distinctUntilChanged()

    suspend fun setStreakCelebratedDate(date: String) {
        dataStore.edit { it[Keys.STREAK_CELEBRATED_DATE] = date }
    }

    // Older versions kept the step state in the settings file so it is read once as a fallback
    private suspend fun legacyStepState(): StepState? {
        val prefs = safeData.first()
        return if (prefs[Keys.STEP_MIGRATED] == true) null else prefs.toStepState()
    }

    suspend fun currentStepState(): StepState? =
        safeStepData.first().toStepState() ?: legacyStepState()

    // Reads the old state and writes the new state in one atomic edit
    suspend fun updateStepState(transform: (StepState?) -> StepState): StepState {
        val fallback = if (safeStepData.first().toStepState() == null) legacyStepState() else null
        var result: StepState? = null
        stepStore.edit { prefs ->
            val updated = transform(prefs.toStepState() ?: fallback)
            prefs[Keys.STATE_DATE] = updated.date.toString()
            prefs[Keys.BASELINE] = updated.baseline
            prefs[Keys.LAST_RAW] = updated.lastRaw
            prefs[Keys.STEPS] = updated.steps
            prefs[Keys.LAST_AT] = updated.lastAt
            prefs[Keys.BOOT_COUNT] = updated.bootCount
            prefs[Keys.SENSOR_SOURCE] = updated.sensorSource.name
            updated.resetCandidateRaw
                ?.let { prefs[Keys.RESET_CANDIDATE_RAW] = it }
                ?: prefs.remove(Keys.RESET_CANDIDATE_RAW)
            updated.lastCounterRaw
                ?.let { prefs[Keys.LAST_COUNTER_RAW] = it }
                ?: prefs.remove(Keys.LAST_COUNTER_RAW)
            prefs[Keys.LAST_COUNTER_BOOT_COUNT] = updated.lastCounterBootCount
            prefs[Keys.FALLBACK_STEPS_SINCE_COUNTER] = updated.fallbackStepsSinceCounter
            result = updated
        }
        if (safeData.first()[Keys.STEP_MIGRATED] != true) {
            dataStore.edit { it[Keys.STEP_MIGRATED] = true }
        }
        return checkNotNull(result)
    }

    private fun Preferences.toServiceHealth(): ServiceHealth = ServiceHealth(
        killCount = this[Keys.KILL_COUNT] ?: 0,
        killWindowStart = this[Keys.KILL_WINDOW_START] ?: 0L,
        lastKillAt = this[Keys.KILL_LAST] ?: 0L,
        snoozeUntil = this[Keys.NUDGE_SNOOZE_UNTIL] ?: 0L,
        hidden = this[Keys.NUDGE_HIDDEN] ?: false
    )

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        // Users from older versions already have a profile so they skip the welcome flow
        val existingUser = this[Keys.NAME] != null ||
            this[Keys.GOAL] != null ||
            this[Keys.HEIGHT_CM] != null ||
            this[Keys.STATE_DATE] != null
        val metricOrder = parseMetrics(this[Keys.DASHBOARD_METRIC_ORDER])
        val storedVisibleMetrics = this[Keys.DASHBOARD_VISIBLE_METRICS]
        val visibleMetrics = storedVisibleMetrics
            ?.split(',')
            ?.mapNotNull { name -> DashboardMetric.entries.firstOrNull { it.name == name } }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: defaults.dashboardVisibleMetrics

        return AppSettings(
            displayName = this[Keys.NAME] ?: defaults.displayName,
            goal = this[Keys.GOAL] ?: Constants.DEFAULT_GOAL,
            heightCm = this[Keys.HEIGHT_CM] ?: Constants.DEFAULT_HEIGHT_CM,
            weightKg = this[Keys.WEIGHT_KG] ?: Constants.DEFAULT_WEIGHT_KG,
            units = enumOrDefault(this[Keys.UNITS], defaults.units),
            themeMode = enumOrDefault(this[Keys.THEME_MODE], defaults.themeMode),
            dynamicColor = this[Keys.DYNAMIC_COLOR] ?: defaults.dynamicColor,
            accent = enumOrDefault(this[Keys.ACCENT], defaults.accent),
            amoled = this[Keys.AMOLED] ?: defaults.amoled,
            font = enumOrDefault(this[Keys.FONT], defaults.font),
            largeText = this[Keys.LARGE_TEXT] ?: defaults.largeText,
            highContrast = this[Keys.HIGH_CONTRAST] ?: defaults.highContrast,
            dashboardMetricOrder = metricOrder,
            dashboardVisibleMetrics = visibleMetrics,
            todayMetricsDefaultView = enumOrDefault(
                this[Keys.TODAY_METRICS_DEFAULT_VIEW],
                defaults.todayMetricsDefaultView
            ),
            calendarMode = enumOrDefault(this[Keys.CALENDAR_MODE], defaults.calendarMode),
            firstDayOfWeek = enumOrDefault(this[Keys.FIRST_DAY], defaults.firstDayOfWeek),
            defaultActivity = enumOrDefault(this[Keys.DEFAULT_ACTIVITY], defaults.defaultActivity),
            keepScreenOn = this[Keys.KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            mapStyle = enumOrDefault(this[Keys.MAP_STYLE], defaults.mapStyle),
            darkMap = this[Keys.DARK_MAP] ?: defaults.darkMap,
            goalAlert = this[Keys.GOAL_ALERT] ?: defaults.goalAlert,
            onboardingDone = this[Keys.ONBOARDED] ?: existingUser
        )
    }

    private fun parseMetrics(value: String?): List<DashboardMetric> {
        val parsed = value?.split(',')
            ?.mapNotNull { name -> DashboardMetric.entries.firstOrNull { it.name == name } }
            .orEmpty()
        return normalizeMetricOrder(parsed)
    }

    private fun normalizeMetricOrder(metrics: List<DashboardMetric>): List<DashboardMetric> =
        (metrics + DashboardMetric.entries).distinct()

    private fun Preferences.toStepState(): StepState? {
        val date = this[Keys.STATE_DATE]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return null
        return StepState(
            date = date,
            baseline = this[Keys.BASELINE] ?: 0L,
            lastRaw = this[Keys.LAST_RAW] ?: 0L,
            steps = this[Keys.STEPS] ?: 0L,
            lastAt = this[Keys.LAST_AT] ?: 0L,
            bootCount = this[Keys.BOOT_COUNT] ?: -1,
            sensorSource = enumValueOrNull<StepSensorSource>(this[Keys.SENSOR_SOURCE])
                ?: StepSensorSource.COUNTER,
            resetCandidateRaw = this[Keys.RESET_CANDIDATE_RAW],
            lastCounterRaw = this[Keys.LAST_COUNTER_RAW],
            lastCounterBootCount = this[Keys.LAST_COUNTER_BOOT_COUNT] ?: -1,
            fallbackStepsSinceCounter = this[Keys.FALLBACK_STEPS_SINCE_COUNTER] ?: 0L
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name == null) return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String?): T? =
        name?.let { enumValues<T>().firstOrNull { value -> value.name == it } }
}
