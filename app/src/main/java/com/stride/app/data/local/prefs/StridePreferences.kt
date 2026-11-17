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
import com.stride.app.core.math.StepState
import com.stride.app.domain.model.AccentColor
import com.stride.app.domain.model.ActivityType
import com.stride.app.domain.model.AppFont
import com.stride.app.domain.model.AppSettings
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.MapStyle
import com.stride.app.domain.model.ThemeMode
import com.stride.app.domain.model.UnitSystem
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class StridePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val STATE_DATE = stringPreferencesKey("state_date")
        val BASELINE = longPreferencesKey("baseline")
        val LAST_RAW = longPreferencesKey("last_raw")
        val STEPS = longPreferencesKey("steps")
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
        val CALENDAR_MODE = stringPreferencesKey("calendar_mode")
        val FIRST_DAY = stringPreferencesKey("first_day_of_week")
        val DEFAULT_ACTIVITY = stringPreferencesKey("default_activity")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val MAP_STYLE = stringPreferencesKey("map_style")
        val DARK_MAP = booleanPreferencesKey("dark_map")
        val GOAL_ALERT = booleanPreferencesKey("goal_alert")
    }

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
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
            prefs[Keys.CALENDAR_MODE] = updated.calendarMode.name
            prefs[Keys.FIRST_DAY] = updated.firstDayOfWeek.name
            prefs[Keys.DEFAULT_ACTIVITY] = updated.defaultActivity.name
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.MAP_STYLE] = updated.mapStyle.name
            prefs[Keys.DARK_MAP] = updated.darkMap
            prefs[Keys.GOAL_ALERT] = updated.goalAlert
        }
    }

    suspend fun goalNotifiedDate(): String? = safeData.first()[Keys.GOAL_NOTIFIED_DATE]

    suspend fun setGoalNotifiedDate(date: String) {
        dataStore.edit { it[Keys.GOAL_NOTIFIED_DATE] = date }
    }

    suspend fun currentStepState(): StepState? = safeData.first().toStepState()

    // Reads the old state and writes the new state in one atomic edit
    suspend fun updateStepState(transform: (StepState?) -> StepState): StepState {
        var result: StepState? = null
        dataStore.edit { prefs ->
            val updated = transform(prefs.toStepState())
            prefs[Keys.STATE_DATE] = updated.date.toString()
            prefs[Keys.BASELINE] = updated.baseline
            prefs[Keys.LAST_RAW] = updated.lastRaw
            prefs[Keys.STEPS] = updated.steps
            result = updated
        }
        return checkNotNull(result)
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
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
            calendarMode = enumOrDefault(this[Keys.CALENDAR_MODE], defaults.calendarMode),
            firstDayOfWeek = enumOrDefault(this[Keys.FIRST_DAY], defaults.firstDayOfWeek),
            defaultActivity = enumOrDefault(this[Keys.DEFAULT_ACTIVITY], defaults.defaultActivity),
            keepScreenOn = this[Keys.KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            mapStyle = enumOrDefault(this[Keys.MAP_STYLE], defaults.mapStyle),
            darkMap = this[Keys.DARK_MAP] ?: defaults.darkMap,
            goalAlert = this[Keys.GOAL_ALERT] ?: defaults.goalAlert
        )
    }

    private fun Preferences.toStepState(): StepState? {
        val date = this[Keys.STATE_DATE]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return null
        return StepState(
            date = date,
            baseline = this[Keys.BASELINE] ?: 0L,
            lastRaw = this[Keys.LAST_RAW] ?: 0L,
            steps = this[Keys.STEPS] ?: 0L
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name == null) return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
