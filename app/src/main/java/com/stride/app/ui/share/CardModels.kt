package com.stride.app.ui.share

import android.content.Context
import com.stride.app.R
import com.stride.app.domain.model.AccentColor
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.RoutePoint
import com.stride.app.domain.model.UnitSystem
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.displayTitle
import com.stride.app.ui.format.labelRes
import com.stride.app.ui.format.primaryMedium
import java.util.Locale

// Sizes in pixels and the safe margins that story apps cover with their own buttons
enum class CardFormat(val width: Int, val height: Int, val safeTop: Int, val safeBottom: Int) {
    STORY(1080, 1920, 210, 250),
    PORTRAIT(1080, 1350, 80, 80),
    SQUARE(1080, 1080, 72, 72),
    WIDE(1920, 1080, 72, 72)
}

enum class CardTheme { NIGHT, AURORA, SUNSET, PAPER, MONO, CLEAR }

enum class CardFontFamily { STRIDE, SANS, SERIF, MONOSPACE }

enum class CardTextAlignment { LEFT, CENTER, RIGHT }

enum class CardContentPosition { TOP, CENTER, BOTTOM }

enum class LineWidth(val factor: Float) { THIN(0.6f), NORMAL(1f), BOLD(1.5f) }

// Color uses the theme gradients and photo uses the picture the person picked or took
enum class BackgroundMode { COLOR, PHOTO }

// How much the picture is darkened so the text stays readable
enum class PhotoDim(val alpha: Float) { OFF(0f), LIGHT(0.2f), MEDIUM(0.4f), STRONG(0.6f) }

data class CardOptions(
    val format: CardFormat = CardFormat.STORY,
    val theme: CardTheme = CardTheme.NIGHT,
    val background: BackgroundMode = BackgroundMode.COLOR,
    val photoDim: PhotoDim = PhotoDim.MEDIUM,
    // Null means the theme picks the line color
    val lineAccent: AccentColor? = null,
    val lineWidth: LineWidth = LineWidth.NORMAL,
    val fontFamily: CardFontFamily = CardFontFamily.STRIDE,
    val fontScale: Float = 1f,
    val textAlignment: CardTextAlignment = CardTextAlignment.LEFT,
    val contentPosition: CardContentPosition = CardContentPosition.BOTTOM,
    val showTitle: Boolean = true,
    val showDate: Boolean = true,
    val showDistance: Boolean = true,
    val showMovingTime: Boolean = true,
    val showPace: Boolean = true,
    val showElevation: Boolean = false,
    val showCalories: Boolean = false,
    val showRoute: Boolean = true,
    val showMarkers: Boolean = true,
    val showPattern: Boolean = true
)

data class CardStat(val label: String, val value: String, val unit: String)

// All text is ready before drawing so the painter needs no strings
data class CardData(
    val brand: String,
    val typeLabel: String,
    val title: String,
    val dateText: String,
    val distance: CardStat,
    val movingTime: CardStat,
    val pace: CardStat,
    val elevation: CardStat,
    val calories: CardStat,
    val noRouteText: String,
    val points: List<RoutePoint>
) {
    companion object {
        fun build(
            context: Context,
            activity: Activity,
            points: List<RoutePoint>,
            units: UnitSystem,
            mode: CalendarMode
        ): CardData {
            val metric = units == UnitSystem.METRIC
            val pace = if (activity.type.usesPace) {
                CardStat(
                    label = context.getString(R.string.label_avg_pace),
                    value = Formatters.paceValue(activity.avgPaceSecPerKm, units),
                    unit = context.getString(if (metric) R.string.unit_per_km else R.string.unit_per_mi)
                )
            } else {
                CardStat(
                    label = context.getString(R.string.label_avg_speed),
                    value = Formatters.speedValue(activity.avgSpeedMps, units),
                    unit = context.getString(if (metric) R.string.unit_kmh else R.string.unit_mph)
                )
            }
            return CardData(
                brand = context.getString(R.string.app_name),
                typeLabel = context.getString(activity.type.labelRes()),
                title = activity.displayTitle(context),
                dateText = activity.date.primaryMedium(mode, Locale.getDefault()),
                distance = CardStat(
                    label = context.getString(R.string.label_distance),
                    value = Formatters.distanceValue(activity.distanceMeters, units),
                    unit = context.getString(if (metric) R.string.unit_km else R.string.unit_mi)
                ),
                movingTime = CardStat(
                    label = context.getString(R.string.label_moving_time),
                    value = Formatters.duration(activity.movingTimeMillis),
                    unit = ""
                ),
                pace = pace,
                elevation = CardStat(
                    label = context.getString(R.string.label_elevation),
                    value = Formatters.elevationValue(activity.elevationGainMeters, units),
                    unit = context.getString(if (metric) R.string.unit_m else R.string.unit_ft)
                ),
                calories = CardStat(
                    label = context.getString(R.string.label_calories),
                    value = Formatters.groupedNumber(activity.caloriesKcal.toLong()),
                    unit = context.getString(R.string.unit_kcal)
                ),
                noRouteText = context.getString(R.string.share_no_route),
                points = points
            )
        }
    }
}
