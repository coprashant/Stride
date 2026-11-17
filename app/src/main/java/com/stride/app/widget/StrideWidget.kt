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
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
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
import com.stride.app.domain.model.CalendarMode
import com.stride.app.domain.model.DualDate
import com.stride.app.domain.model.ThemeMode
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.primaryMedium
import com.stride.app.ui.theme.Palette
import java.util.Locale

class StrideWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataLoader.load(context) { date: DualDate, settings ->
            date.primaryMedium(settings.calendarMode, Locale.getDefault())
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
    val accent: ColorProvider
)

// Light and dark colors come from the same palette as the app so the widget matches the chosen accent
private fun widgetColors(data: WidgetData): WidgetColors {
    val s = data.settings
    val light = Palette.scheme(s.accent, dark = false, amoled = false)
    val dark = Palette.scheme(s.accent, dark = true, amoled = s.amoled)

    fun pick(selector: (androidx.compose.material3.ColorScheme) -> Color): ColorProvider = when (s.themeMode) {
        ThemeMode.LIGHT -> ColorProvider(day = selector(light), night = selector(light))
        ThemeMode.DARK -> ColorProvider(day = selector(dark), night = selector(dark))
        ThemeMode.SYSTEM -> ColorProvider(day = selector(light), night = selector(dark))
    }

    return WidgetColors(
        background = pick { it.surfaceContainer },
        onBackground = pick { it.onSurface },
        muted = pick { it.onSurfaceVariant },
        primary = pick { it.primary },
        track = pick { it.surfaceContainerHighest },
        accent = pick { it.tertiary }
    )
}

@Composable
private fun WidgetContent(context: Context, data: WidgetData) {
    val c = widgetColors(data)
    val units = data.settings.units
    val stepsText = Formatters.groupedNumber(data.steps.toLong())
    val goalText = Formatters.groupedNumber(data.goal.toLong())
    val percent = (data.progress * 100).toInt()
    val distance = Formatters.distanceValue(data.distanceMeters, units) + " " +
        context.getString(
            if (units == com.stride.app.domain.model.UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi
        )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(c.background)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = context.getString(R.string.widget_title),
                style = TextStyle(color = c.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = data.dateText,
                style = TextStyle(color = c.muted, fontSize = 12.sp)
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stepsText,
                style = TextStyle(color = c.onBackground, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = context.getString(R.string.widget_steps_label),
                style = TextStyle(color = c.muted, fontSize = 13.sp)
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        LinearProgressIndicator(
            progress = data.progress,
            modifier = GlanceModifier.fillMaxWidth(),
            color = c.primary,
            backgroundColor = c.track
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = context.getString(R.string.widget_goal_percent, percent, goalText),
            style = TextStyle(color = c.muted, fontSize = 12.sp)
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = distance,
                style = TextStyle(color = c.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            )
            Spacer(modifier = GlanceModifier.width(12.dp))
            Text(
                text = Formatters.groupedNumber(data.calories.toLong()) + " " + context.getString(R.string.unit_kcal),
                style = TextStyle(color = c.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            if (data.streak > 0) {
                Text(
                    text = context.getString(R.string.widget_streak, Formatters.number(data.streak)),
                    style = TextStyle(color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
