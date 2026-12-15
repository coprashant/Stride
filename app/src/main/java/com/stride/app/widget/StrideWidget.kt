package com.stride.app.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.stride.app.MainActivity
import com.stride.app.R
import com.stride.app.domain.model.ThemeMode
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.theme.Palette
import com.stride.app.ui.theme.withHighContrast
import java.util.Locale

enum class WidgetSize { SMALL, MEDIUM, LARGE }

open class StrideWidget(private val widgetSize: WidgetSize = WidgetSize.MEDIUM) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Match app locale
        val appContext = context.applicationContext
        val locale = appContext.resources.configuration.locales[0] ?: Locale.getDefault()
        // Include week only on large
        val data = WidgetDataLoader.load(appContext, locale, includeWeek = widgetSize == WidgetSize.LARGE)
        provideContent {
            WidgetContent(appContext, data, widgetSize)
        }
    }
}

class SmallStrideWidget : StrideWidget(WidgetSize.SMALL)

class LargeStrideWidget : StrideWidget(WidgetSize.LARGE)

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

private fun widgetColors(context: Context, data: WidgetData): WidgetColors {
    val settings = data.settings
    val supportsDynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val light = if (supportsDynamic) {
        dynamicLightColorScheme(context)
    } else {
        Palette.scheme(settings.accent, dark = false, amoled = false)
    }
    val dark = if (supportsDynamic) {
        dynamicDarkColorScheme(context).let { scheme ->
            if (settings.amoled) {
                scheme.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceDim = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF090B0A)
                )
            } else {
                scheme
            }
        }
    } else {
        Palette.scheme(settings.accent, dark = true, amoled = settings.amoled)
    }
    val lightScheme = if (settings.highContrast) light.withHighContrast() else light
    val darkScheme = if (settings.highContrast) dark.withHighContrast() else dark

    fun pick(selector: (ColorScheme) -> Color): ColorProvider = when (settings.themeMode) {
        ThemeMode.LIGHT -> androidx.glance.color.ColorProvider(day = selector(lightScheme), night = selector(lightScheme))
        ThemeMode.DARK -> androidx.glance.color.ColorProvider(day = selector(darkScheme), night = selector(darkScheme))
        ThemeMode.SYSTEM -> androidx.glance.color.ColorProvider(day = selector(lightScheme), night = selector(darkScheme))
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

@androidx.compose.runtime.Composable
private fun WidgetContent(context: Context, data: WidgetData, widgetSize: WidgetSize) {
    val colors = widgetColors(context, data)
    val size = LocalSize.current
    val compact = size.width < 220.dp || size.height < 160.dp
    val padding = if (compact) 10.dp else 14.dp
    // Open main screen on widget tap
    val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .cornerRadius(24.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(padding),
        verticalAlignment = if (widgetSize == WidgetSize.LARGE) Alignment.Top else Alignment.CenterVertically
    ) {
        when (widgetSize) {
            WidgetSize.SMALL -> SmallContent(context, data, colors, compact)
            WidgetSize.MEDIUM -> MediumContent(context, data, colors, compact)
            WidgetSize.LARGE -> LargeContent(context, data, colors)
        }
    }
}

@androidx.compose.runtime.Composable
private fun SmallContent(context: Context, data: WidgetData, colors: WidgetColors, compact: Boolean) {
    Header(context, data, colors, compact, showDate = false)
    Spacer(modifier = GlanceModifier.height(4.dp))
    StepsValue(context, data.steps, colors, compact, small = true)
    Spacer(modifier = GlanceModifier.height(4.dp))
    ProgressBar(data, colors, compact)
    Spacer(modifier = GlanceModifier.height(4.dp))
    Text(
        text = context.getString(R.string.widget_percent, (data.progress * 100).toInt()),
        maxLines = 1,
        style = TextStyle(color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    )
}

@androidx.compose.runtime.Composable
private fun MediumContent(context: Context, data: WidgetData, colors: WidgetColors, compact: Boolean) {
    Header(context, data, colors, compact, showDate = !compact)
    Spacer(modifier = GlanceModifier.height(4.dp))
    StepsValue(context, data.steps, colors, compact)
    Spacer(modifier = GlanceModifier.height(4.dp))
    ProgressBar(data, colors, compact)
    Spacer(modifier = GlanceModifier.height(4.dp))
    Text(
        text = goalSummary(context, data),
        maxLines = 1,
        style = TextStyle(color = colors.muted, fontSize = 11.sp)
    )
    Spacer(modifier = GlanceModifier.height(if (compact) 4.dp else 8.dp))
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StatPill(
            text = distanceText(context, data),
            backgroundColor = colors.pillBackground,
            textColor = colors.onPill,
            compact = compact
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        StatPill(
            text = caloriesText(context, data),
            backgroundColor = colors.pillBackground,
            textColor = colors.onPill,
            compact = compact
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        RecordButton(context, context.getString(R.string.widget_record), colors)
    }
}

@androidx.compose.runtime.Composable
private fun LargeContent(context: Context, data: WidgetData, colors: WidgetColors) {
    Header(context, data, colors, compact = false, showDate = true)
    Spacer(modifier = GlanceModifier.height(4.dp))
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StepsValue(context, data.steps, colors, compact = false)
        Spacer(modifier = GlanceModifier.defaultWeight())
        StatPill(
            text = context.getString(R.string.widget_streak, Formatters.number(data.streak)),
            backgroundColor = colors.accentContainer,
            textColor = colors.onAccentContainer,
            compact = false
        )
    }
    Spacer(modifier = GlanceModifier.height(4.dp))
    ProgressBar(data, colors, compact = false)
    Spacer(modifier = GlanceModifier.height(3.dp))
    Text(
        text = goalSummary(context, data),
        maxLines = 1,
        style = TextStyle(color = colors.muted, fontSize = 11.sp)
    )
    Spacer(modifier = GlanceModifier.height(5.dp))
    Text(
        text = context.getString(R.string.widget_weekly_title),
        maxLines = 1,
        style = TextStyle(color = colors.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    )
    Spacer(modifier = GlanceModifier.height(2.dp))

    val maximum = data.week.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1
    data.week.forEach { day ->
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = day.label,
                maxLines = 1,
                modifier = GlanceModifier.width(24.dp),
                style = TextStyle(color = colors.muted, fontSize = 10.sp)
            )
            LinearProgressIndicator(
                progress = (day.steps.toFloat() / maximum).coerceIn(0f, 1f),
                modifier = GlanceModifier.defaultWeight().height(4.dp).cornerRadius(2.dp),
                color = colors.primary,
                backgroundColor = colors.track
            )
            Text(
                text = Formatters.groupedNumber(day.steps.toLong()),
                maxLines = 1,
                modifier = GlanceModifier.width(42.dp).padding(start = 4.dp),
                style = TextStyle(color = colors.onBackground, fontSize = 10.sp, textAlign = TextAlign.End)
            )
        }
    }

    Spacer(modifier = GlanceModifier.height(4.dp))
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(modifier = GlanceModifier.defaultWeight())
        RecordButton(context, context.getString(R.string.widget_record), colors)
    }
}

@androidx.compose.runtime.Composable
private fun Header(
    context: Context,
    data: WidgetData,
    colors: WidgetColors,
    compact: Boolean,
    showDate: Boolean
) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = context.getString(R.string.widget_title),
            maxLines = 1,
            style = TextStyle(
                color = colors.primary,
                fontSize = if (compact) 11.sp else 13.sp,
                fontWeight = FontWeight.Bold
            )
        )
        if (showDate) {
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = data.dateText,
                maxLines = 1,
                style = TextStyle(color = colors.muted, fontSize = 11.sp)
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun StepsValue(
    context: Context,
    steps: Int,
    colors: WidgetColors,
    compact: Boolean,
    small: Boolean = false
) {
    val text = Formatters.groupedNumber(steps.toLong())
    val size = if (small) {
        when {
            text.length > 7 -> 14.sp
            text.length > 5 -> 17.sp
            text.length > 4 -> 20.sp
            else -> 24.sp
        }
    } else {
        when {
            text.length > 7 -> 20.sp
            text.length > 5 -> 24.sp
            compact -> 28.sp
            else -> 34.sp
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            maxLines = 1,
            style = TextStyle(color = colors.onBackground, fontSize = size, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = GlanceModifier.width(5.dp))
        Text(
            text = context.getString(R.string.widget_steps_label),
            maxLines = 1,
            style = TextStyle(color = colors.muted, fontSize = 11.sp)
        )
    }
}

@androidx.compose.runtime.Composable
private fun ProgressBar(data: WidgetData, colors: WidgetColors, compact: Boolean) {
    val goalReached = data.progress >= 1f
    LinearProgressIndicator(
        progress = data.progress,
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(if (compact) 6.dp else 8.dp)
            .cornerRadius(if (compact) 3.dp else 4.dp),
        color = if (goalReached) colors.accent else colors.primary,
        backgroundColor = colors.track
    )
}

private fun goalSummary(context: Context, data: WidgetData): String =
    if (data.progress >= 1f) {
        context.getString(R.string.widget_goal_reached)
    } else {
        context.getString(
            R.string.widget_goal_percent,
            (data.progress * 100).toInt(),
            Formatters.groupedNumber(data.goal.toLong())
        )
    }

private fun distanceText(context: Context, data: WidgetData): String {
    val unit = context.getString(
        if (data.settings.units == com.stride.app.domain.model.UnitSystem.METRIC) {
            R.string.unit_km
        } else {
            R.string.unit_mi
        }
    )
    return "${Formatters.distanceValue(data.distanceMeters, data.settings.units)} $unit"
}

private fun caloriesText(context: Context, data: WidgetData): String =
    "${Formatters.groupedNumber(data.calories.toLong())} ${context.getString(R.string.unit_kcal)}"

@androidx.compose.runtime.Composable
private fun RecordButton(context: Context, label: String, colors: WidgetColors) {
    Box(
        modifier = GlanceModifier
            .background(colors.accentContainer)
            .cornerRadius(12.dp)
            .clickable(actionStartActivity(recordIntent(context)))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(color = colors.onAccentContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )
    }
}

// Separate action for record button
private const val ACTION_OPEN_RECORD = "com.stride.app.action.OPEN_RECORD"

private fun recordIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = ACTION_OPEN_RECORD
        putExtra(MainActivity.EXTRA_OPEN_RECORD_FROM_WIDGET, true)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

@androidx.compose.runtime.Composable
private fun StatPill(
    text: String,
    backgroundColor: ColorProvider,
    textColor: ColorProvider,
    compact: Boolean
) {
    Box(
        modifier = GlanceModifier
            .background(backgroundColor)
            .cornerRadius(12.dp)
            .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            style = TextStyle(color = textColor, fontSize = if (compact) 10.sp else 12.sp, fontWeight = FontWeight.Medium)
        )
    }
}