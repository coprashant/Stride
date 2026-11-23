package com.stride.app.data.backup

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.stride.app.BuildConfig
import com.stride.app.core.Constants
import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.date.BsDateConverter
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.data.local.db.StrideDatabase
import com.stride.app.data.local.db.dao.ActivityDao
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.data.local.db.entity.DailyStepEntity
import com.stride.app.data.local.db.entity.RoutePointEntity
import com.stride.app.domain.model.ActivityType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

data class ExportSummary(val days: Int, val activities: Int)

// added counts new data, duplicates were already on the phone, invalid could not be used
data class ImportSummary(val days: Int, val activities: Int, val duplicates: Int, val invalid: Int)

class BackupFormatException(message: String) : Exception(message)

// Writes and reads one JSON file with the step history and all finished activities
// The file is streamed so a long history never has to fit in memory at once
// Importing only adds what is missing and never removes or replaces data already on the phone
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: StrideDatabase,
    private val activityDao: ActivityDao,
    private val stepDao: DailyStepDao,
    private val bsConverter: BsDateConverter,
    private val dateProvider: AdDateProvider,
    private val dispatchers: DispatcherProvider
) {

    suspend fun export(uri: Uri): Result<ExportSummary> = withContext(dispatchers.io) {
        try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Could not open the file")
            val summary = stream.use { out ->
                JsonWriter(BufferedWriter(OutputStreamWriter(out, Charsets.UTF_8))).use { writer ->
                    write(writer)
                }
            }
            Result.success(summary)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun import(uri: Uri): Result<ImportSummary> = withContext(dispatchers.io) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Could not open the file")
            val summary = stream.use { input ->
                JsonReader(BufferedReader(InputStreamReader(input, Charsets.UTF_8))).use { reader ->
                    read(reader)
                }
            }
            Result.success(summary)
        } catch (error: CancellationException) {
            throw error
        } catch (error: BackupFormatException) {
            Result.failure(error)
        } catch (error: Exception) {
            // Broken or unrelated files surface here as reader and number errors
            Result.failure(BackupFormatException(error.message ?: "Unreadable file"))
        }
    }

    // ---------------------------------------------------------------- export

    private fun write(writer: JsonWriter): ExportSummary {
        val days = stepDao.allForBackup()
        val activities = activityDao.finishedForBackup()

        writer.beginObject()
        writer.name("app").value(APP_ID)
        writer.name("format").value(FORMAT_VERSION.toLong())
        writer.name("exportedAt").value(dateProvider.nowMillis())
        writer.name("appVersion").value(BuildConfig.VERSION_NAME)

        writer.name("dailySteps").beginArray()
        days.forEach { day ->
            writer.beginObject()
            writer.name("date").value(day.adDate)
            writer.name("bsDate").value(day.bsDate)
            writer.name("steps").value(day.steps.toLong())
            writer.name("goal").value(day.goal.toLong())
            writer.name("updatedAt").value(day.updatedAt)
            writer.endObject()
        }
        writer.endArray()

        writer.name("activities").beginArray()
        activities.forEach { activity ->
            writer.beginObject()
            writer.name("type").value(activity.type)
            writer.name("title").value(activity.title)
            writer.name("startTime").value(activity.startTime)
            writer.name("endTime").value(activity.endTime ?: activity.startTime)
            writer.name("date").value(activity.adDate)
            writer.name("bsDate").value(activity.bsDate)
            writer.name("distanceMeters").value(finite(activity.distanceMeters))
            writer.name("pausedTotalMillis").value(activity.pausedTotalMillis)
            writer.name("movingTimeMillis").value(activity.movingTimeMillis)
            writer.name("elevationGainMeters").value(finite(activity.elevationGainMeters))
            writer.name("maxSpeedMps").value(finite(activity.maxSpeedMps))
            writer.name("caloriesKcal").value(activity.caloriesKcal.toLong())

            // One short array per point keeps long routes small: lat, lon, time, altitude, speed
            writer.name("points").beginArray()
            activityDao.pointsForBackup(activity.id).forEach { point ->
                writer.beginArray()
                writer.value(point.latitude)
                writer.value(point.longitude)
                writer.value(point.timestamp)
                if (point.altitude != null) writer.value(finite(point.altitude)) else writer.nullValue()
                if (point.speed != null) writer.value(finite(point.speed)) else writer.nullValue()
                writer.endArray()
            }
            writer.endArray()
            writer.endObject()
        }
        writer.endArray()
        writer.endObject()
        return ExportSummary(days = days.size, activities = activities.size)
    }

    private fun finite(value: Double): Double = if (value.isFinite()) value else 0.0

    // ---------------------------------------------------------------- import

    private fun read(reader: JsonReader): ImportSummary {
        val today = dateProvider.today()
        var days = 0
        var activities = 0
        var duplicates = 0
        var invalid = 0
        var knownApp = false
        var knownFormat = false

        if (reader.peek() != JsonToken.BEGIN_OBJECT) throw BackupFormatException("Not a Stride backup")
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "app" -> {
                    if (reader.nextString() != APP_ID) throw BackupFormatException("Not a Stride backup")
                    knownApp = true
                }
                "format" -> {
                    val version = reader.nextInt()
                    if (version < 1 || version > FORMAT_VERSION) {
                        throw BackupFormatException("Backup version $version is not supported")
                    }
                    knownFormat = true
                }
                "dailySteps" -> {
                    requireHeader(knownApp, knownFormat)
                    val result = readDays(reader, today)
                    days += result.first
                    invalid += result.second
                }
                "activities" -> {
                    requireHeader(knownApp, knownFormat)
                    reader.beginArray()
                    while (reader.hasNext()) {
                        when (readActivity(reader)) {
                            Outcome.ADDED -> activities++
                            Outcome.DUPLICATE -> duplicates++
                            Outcome.INVALID -> invalid++
                        }
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        requireHeader(knownApp, knownFormat)
        return ImportSummary(days = days, activities = activities, duplicates = duplicates, invalid = invalid)
    }

    private fun requireHeader(knownApp: Boolean, knownFormat: Boolean) {
        if (!knownApp || !knownFormat) throw BackupFormatException("Not a Stride backup")
    }

    private enum class Outcome { ADDED, DUPLICATE, INVALID }

    // Returns how many days were added or raised and how many rows were unusable
    private fun readDays(reader: JsonReader, today: LocalDate): Pair<Int, Int> {
        var changed = 0
        var invalid = 0
        val batch = ArrayList<DailyStepEntity>(BATCH_SIZE)

        fun flush() {
            if (batch.isEmpty()) return
            val rows = ArrayList(batch)
            batch.clear()
            database.runInTransaction(Runnable {
                rows.forEach { row ->
                    val existing = stepDao.dayForBackup(row.adDate)
                    when {
                        existing == null -> {
                            stepDao.upsertForBackup(row)
                            changed++
                        }
                        // A larger count wins so a restore never lowers today's numbers
                        row.steps > existing.steps -> {
                            stepDao.upsertForBackup(
                                existing.copy(steps = row.steps, updatedAt = max(existing.updatedAt, row.updatedAt))
                            )
                            changed++
                        }
                    }
                }
            })
        }

        reader.beginArray()
        while (reader.hasNext()) {
            val row = readDay(reader, today)
            if (row == null) invalid++ else batch += row
            if (batch.size >= BATCH_SIZE) flush()
        }
        reader.endArray()
        flush()
        return changed to invalid
    }

    private fun readDay(reader: JsonReader, today: LocalDate): DailyStepEntity? {
        var date: String? = null
        var steps = -1L
        var goal = Constants.DEFAULT_GOAL.toLong()
        var updatedAt = 0L
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "date" -> date = reader.nextStringOrNull()
                "steps" -> steps = reader.nextLongOrDefault(-1L)
                "goal" -> goal = reader.nextLongOrDefault(goal)
                "updatedAt" -> updatedAt = reader.nextLongOrDefault(0L)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val day = parseDate(date) ?: return null
        // A future date can only come from a wrong clock and would never match a real day
        if (day.isAfter(today) || steps < 0L) return null
        return DailyStepEntity(
            adDate = day.toString(),
            bsDate = bsConverter.toDualDate(day).bsText,
            steps = steps.coerceAtMost(MAX_DAILY_STEPS).toInt(),
            goal = if (goal in Constants.MIN_GOAL.toLong()..Constants.MAX_GOAL.toLong()) goal.toInt() else Constants.DEFAULT_GOAL,
            updatedAt = updatedAt
        )
    }

    private fun readActivity(reader: JsonReader): Outcome {
        var type = ActivityType.WALK.name
        var title = ""
        var start = 0L
        var end = 0L
        var date: String? = null
        var distance = 0.0
        var paused = 0L
        var moving = 0L
        var climb = 0.0
        var maxSpeed = 0.0
        var calories = 0L
        val points = ArrayList<RoutePointEntity>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "type" -> type = reader.nextStringOrNull() ?: type
                "title" -> title = reader.nextStringOrNull().orEmpty()
                "startTime" -> start = reader.nextLongOrDefault(0L)
                "endTime" -> end = reader.nextLongOrDefault(0L)
                "date" -> date = reader.nextStringOrNull()
                "distanceMeters" -> distance = reader.nextDoubleOrDefault(0.0)
                "pausedTotalMillis" -> paused = reader.nextLongOrDefault(0L)
                "movingTimeMillis" -> moving = reader.nextLongOrDefault(0L)
                "elevationGainMeters" -> climb = reader.nextDoubleOrDefault(0.0)
                "maxSpeedMps" -> maxSpeed = reader.nextDoubleOrDefault(0.0)
                "caloriesKcal" -> calories = reader.nextLongOrDefault(0L)
                "points" -> readPoints(reader, points)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (start <= 0L || end <= start || distance < 0.0 || !distance.isFinite()) return Outcome.INVALID
        if (activityDao.idByStartTime(start) != null) return Outcome.DUPLICATE

        val day = parseDate(date) ?: Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalDate()
        val entity = ActivityEntity(
            startTime = start,
            endTime = end,
            distanceMeters = distance,
            adDate = day.toString(),
            bsDate = bsConverter.toDualDate(day).bsText,
            type = ActivityType.fromName(type).name,
            title = title.trim().take(MAX_TITLE_LENGTH),
            pausedAt = null,
            pausedTotalMillis = paused.coerceAtLeast(0L),
            movingTimeMillis = moving.coerceIn(0L, end - start),
            elevationGainMeters = if (climb.isFinite()) climb.coerceAtLeast(0.0) else 0.0,
            maxSpeedMps = if (maxSpeed.isFinite()) maxSpeed.coerceAtLeast(0.0) else 0.0,
            caloriesKcal = calories.coerceIn(0L, MAX_CALORIES).toInt()
        )
        points.sortBy { it.timestamp }

        // The activity and its route go in together or not at all
        var added = false
        database.runInTransaction(Runnable {
            if (activityDao.idByStartTime(start) != null) return@Runnable
            val id = activityDao.insertForBackup(entity)
            activityDao.insertPointsForBackup(points.map { it.copy(sessionId = id) })
            added = true
        })
        return if (added) Outcome.ADDED else Outcome.DUPLICATE
    }

    // Each point is [latitude, longitude, time, altitude or null, speed or null]
    private fun readPoints(reader: JsonReader, into: MutableList<RoutePointEntity>) {
        reader.beginArray()
        while (reader.hasNext()) {
            var latitude = Double.NaN
            var longitude = Double.NaN
            var time = 0L
            var altitude: Double? = null
            var speed: Double? = null
            reader.beginArray()
            var index = 0
            while (reader.hasNext()) {
                when (index) {
                    0 -> latitude = reader.nextDoubleOrDefault(Double.NaN)
                    1 -> longitude = reader.nextDoubleOrDefault(Double.NaN)
                    2 -> time = reader.nextLongOrDefault(0L)
                    3 -> altitude = reader.nextDoubleOrNull()
                    4 -> speed = reader.nextDoubleOrNull()
                    else -> reader.skipValue()
                }
                index++
            }
            reader.endArray()
            val valid = latitude in -90.0..90.0 && longitude in -180.0..180.0 && time > 0L
            if (valid) {
                into += RoutePointEntity(
                    sessionId = 0L,
                    latitude = latitude,
                    longitude = longitude,
                    timestamp = time,
                    altitude = altitude?.takeIf { it.isFinite() },
                    speed = speed?.takeIf { it.isFinite() }
                )
            }
        }
        reader.endArray()
    }

    private fun parseDate(text: String?): LocalDate? = try {
        text?.let { LocalDate.parse(it) }
    } catch (error: Exception) {
        null
    }

    // Reader helpers that accept null and numbers written as text instead of failing the whole file
    private fun JsonReader.nextStringOrNull(): String? {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return null
        }
        return nextString()
    }

    private fun JsonReader.nextLongOrDefault(default: Long): Long {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return default
        }
        return try {
            nextLong()
        } catch (error: NumberFormatException) {
            default
        }
    }

    private fun JsonReader.nextDoubleOrNull(): Double? {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return null
        }
        return try {
            nextDouble()
        } catch (error: NumberFormatException) {
            null
        }
    }

    private fun JsonReader.nextDoubleOrDefault(default: Double): Double = nextDoubleOrNull() ?: default

    private companion object {
        const val APP_ID = "stride"
        const val FORMAT_VERSION = 1
        const val BATCH_SIZE = 200
        const val MAX_DAILY_STEPS = 500_000L
        const val MAX_CALORIES = 100_000L
        const val MAX_TITLE_LENGTH = 120
    }
}
