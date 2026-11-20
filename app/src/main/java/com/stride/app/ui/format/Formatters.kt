package com.stride.app.ui.format

import com.stride.app.domain.model.UnitSystem
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

// Number text for distance and time and it follows the device locale
object Formatters {
    const val METERS_PER_MILE = 1609.344
    private const val KM_PER_MILE = 1.609344
    private const val FEET_PER_METER = 3.28084

    fun distanceValue(meters: Double, units: UnitSystem): String {
        val value = if (units == UnitSystem.METRIC) meters / 1000.0 else meters / METERS_PER_MILE
        return String.format(Locale.getDefault(), "%.2f", value)
    }

    // Pace is given in seconds per kilometer and shown as minutes and seconds
    fun paceValue(secPerKm: Double?, units: UnitSystem): String {
        if (secPerKm == null || secPerKm.isNaN() || secPerKm.isInfinite() || secPerKm <= 0.0) return "--"
        val seconds = if (units == UnitSystem.METRIC) secPerKm else secPerKm * KM_PER_MILE
        val total = seconds.roundToInt()
        return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60)
    }

    fun speedValue(metersPerSecond: Double, units: UnitSystem): String {
        val kmh = metersPerSecond * 3.6
        val value = if (units == UnitSystem.METRIC) kmh else kmh / KM_PER_MILE
        return String.format(Locale.getDefault(), "%.1f", value)
    }

    fun elevationValue(meters: Double, units: UnitSystem): String {
        val value = if (units == UnitSystem.METRIC) meters else meters * FEET_PER_METER
        return String.format(Locale.getDefault(), "%d", value.roundToInt())
    }

    fun duration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }

    fun splitMeters(units: UnitSystem): Double =
        if (units == UnitSystem.METRIC) 1000.0 else METERS_PER_MILE

    // Whole number without grouping so day and year numbers use local digits
    fun number(value: Int): String = formats().plain.format(value.toLong())

    fun groupedNumber(value: Long): String = formats().grouped.format(value)

    // Number formats are costly to build so each thread keeps one pair per locale
    private class Formats(val locale: Locale) {
        val plain: NumberFormat = NumberFormat.getIntegerInstance(locale).apply { isGroupingUsed = false }
        val grouped: NumberFormat = NumberFormat.getIntegerInstance(locale)
    }

    private val cache = ThreadLocal<Formats>()

    private fun formats(): Formats {
        val locale = Locale.getDefault()
        val cached = cache.get()
        if (cached != null && cached.locale == locale) return cached
        return Formats(locale).also { cache.set(it) }
    }
}
