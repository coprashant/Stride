package com.stride.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.stride.app.MainActivity
import com.stride.app.R
import com.stride.app.domain.model.DualDate
import com.stride.app.domain.model.ThemeMode
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.primaryMedium
import com.stride.app.ui.theme.Palette
import java.util.Locale

class StrideWidget : GlanceAppWidget() {

    // Load widget data
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val data = WidgetDataLoader.load(context) { date: DualDate, settings ->
            date.primaryMedium(settings.calendarMode, locale)
        }
        provideContent {
            WidgetContent(context, data)
        }
    }
}

private class WidgetColors(
    val background: ColorProvider,
    val onBackground: ColorProvider,
    val muted: ColorProvider,
    val primary: ColorProvider,
    val track: ColorProvider,
    val pillBackground: ColorProvider,
    val onPill: ColorProvider,
    val accent: ColorProvider,
    val accentContainer: ColorProvider,
    val onAccentContainer: ColorProvider
)

// Map theme colors
private fun widgetColors(data: WidgetData): WidgetColors {
    val s = data.settings
    val light = Palette.scheme(s.accent, dark = false, amoled = false)
    val dark = Palette.scheme(s.accent, dark = true, amoled = s.amoled)

    fun pick(selector: (androidx.compose.material3.ColorScheme) -> Color): ColorProvider = when (s.themeMode) {
        ThemeMode.LIGHT -> androidx.glance.color.ColorProvider(day = selector(light), night = selector(light))
        ThemeMode.DARK -> androidx.glance.color.ColorProvider(day = selector(dark), night = selector(dark))
        ThemeMode.SYSTEM -> androidx.glance.color.ColorProvider(day = selector(light), night = selector(dark))
    }

    return WidgetColors(
        background = pick { it.surfaceContainer },
        onBackground = pick { it.onSurface },
        muted = pick { it.onSurfaceVariant },
        primary = pick { it.primary },
        track = pick { it.surfaceContainerHighest },
        pillBackground = pick { it.surfaceContainerHigh },
        onPill = pick { it.onSurface },
        accent = pick { it.tertiary },
        accentContainer = pick { it.tertiaryContainer },
        onAccentContainer = pick { it.onTertiaryContainer }
    )
}

@Composable
private fun WidgetContent(context: Context, data: WidgetData) {
    val c = widgetColors(data)
    val units = data.settings.units
    val stepsText = Formatters.groupedNumber(data.steps.toLong())
    val goalText = Formatters.groupedNumber(data.goal.toLong())
    val safeProgress = data.progress.coerceIn(0f, 1f)
    val isGoalReached = data.progress >= 1f
    val percent = (data.progress * 100).toInt()
    val unitLabel = context.getString(
        if (units == com.stride.app.domain.model.UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi
    )
    val distanceText = "${Formatters.distanceValue(data.distanceMeters, units)} $unitLabel"
    val caloriesText = "${Formatters.groupedNumber(data.calories.toLong())} ${context.getString(R.string.unit_kcal)}"

    // Highlight progress when goal is met
    val activeProgressColor = if (isGoalReached) c.accent else c.primary
    val goalSummaryColor = if (isGoalReached) c.accent else c.muted

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(c.background)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Header row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.widget_title),
                maxLines = 1,
                style = TextStyle(
                    color = c.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = data.dateText,
                maxLines = 1,
                style = TextStyle(
                    color = c.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Steps and streak pill
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stepsText,
                maxLines = 1,
                style = TextStyle(
                    color = c.onBackground,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = context.getString(R.string.widget_steps_label),
                maxLines = 1,
                style = TextStyle(
                    color = c.muted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            if (data.streak > 0) {
                StatPill(
                    text = context.getString(R.string.widget_streak, Formatters.number(data.streak)),
                    backgroundColor = c.accentContainer,
                    textColor = c.onAccentContainer,
                    bold = true
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Goal progress bar
        LinearProgressIndicator(
            progress = safeProgress,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(8.dp)
                .cornerRadius(4.dp),
            color = activeProgressColor,
            backgroundColor = c.track
        )

        Spacer(modifier = GlanceModifier.height(6.dp))

        Text(
            text = context.getString(R.string.widget_goal_percent, percent, goalText),
            maxLines = 1,
            style = TextStyle(
                color = goalSummaryColor,
                fontSize = 12.sp,
                fontWeight = if (isGoalReached) FontWeight.Bold else FontWeight.Normal
            )
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Stat pills row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatPill(
                text = distanceText,
                backgroundColor = c.pillBackground,
                textColor = c.onPill
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            StatPill(
                text = caloriesText,
                backgroundColor = c.pillBackground,
                textColor = c.onPill
            )
        }
    }
}

// Rounded container for compact metrics
@Composable
private fun StatPill(
    text: String,
    backgroundColor: ColorProvider,
    textColor: ColorProvider,
    bold: Boolean = false
) {
    Box(
        modifier = GlanceModifier
            .background(backgroundColor)
            .cornerRadius(12.dp)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            style = TextStyle(
                color = textColor,
                fontSize = 12.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}