package com.stride.app.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.stride.app.domain.model.AppSettings
import kotlin.math.pow

private val StrideShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun StrideTheme(
    settings: AppSettings,
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val useDynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val baseColorScheme: ColorScheme = if (useDynamic) {
        val context = LocalContext.current
        val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (darkTheme && settings.amoled) dynamic.toPureBlack() else dynamic
    } else {
        // Rebuild only when accent, theme brightness, or AMOLED mode changes
        remember(settings.accent, darkTheme, settings.amoled) {
            Palette.scheme(settings.accent, darkTheme, settings.amoled)
        }
    }
    val colorScheme = if (settings.highContrast) baseColorScheme.withHighContrast() else baseColorScheme
    val typography = remember(settings.font, settings.largeText) {
        strideTypography(settings.font, if (settings.largeText) 1.15f else 1f)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = StrideShapes,
        content = content
    )
}

internal fun ColorScheme.withHighContrast(): ColorScheme {
    val minimum = 7f
    val adjustedPrimary = contrastColor(primary, background, minimum)
    val adjustedSecondary = contrastColor(secondary, background, minimum)
    val adjustedTertiary = contrastColor(tertiary, background, minimum)
    val adjustedError = contrastColor(error, background, minimum)
    return copy(
        primary = adjustedPrimary,
        onPrimary = contrastColor(onPrimary, adjustedPrimary, minimum),
        onPrimaryContainer = contrastColor(onPrimaryContainer, primaryContainer, minimum),
        secondary = adjustedSecondary,
        onSecondary = contrastColor(onSecondary, adjustedSecondary, minimum),
        onSecondaryContainer = contrastColor(onSecondaryContainer, secondaryContainer, minimum),
        tertiary = adjustedTertiary,
        onTertiary = contrastColor(onTertiary, adjustedTertiary, minimum),
        onTertiaryContainer = contrastColor(onTertiaryContainer, tertiaryContainer, minimum),
        onBackground = contrastColor(onBackground, background, minimum),
        onSurface = contrastColor(onSurface, surface, minimum),
        onSurfaceVariant = contrastColor(onSurfaceVariant, surface, minimum),
        outline = contrastColor(outline, background, minimum),
        outlineVariant = contrastColor(outlineVariant, background, 4.5f),
        error = adjustedError,
        onError = contrastColor(onError, adjustedError, minimum),
        onErrorContainer = contrastColor(onErrorContainer, errorContainer, minimum),
        inversePrimary = contrastColor(inversePrimary, inverseSurface, minimum),
        inverseOnSurface = contrastColor(inverseOnSurface, inverseSurface, minimum)
    )
}

private fun contrastColor(foreground: Color, background: Color, minimum: Float): Color {
    val endpoint = listOf(Color.Black, Color.White)
        .maxBy { contrastRatio(it, background) }
    val target = minimum.coerceAtMost(contrastRatio(endpoint, background))
    if (contrastRatio(foreground, background) >= target) return foreground

    var low = 0f
    var high = 1f
    repeat(18) {
        val amount = (low + high) / 2f
        if (contrastRatio(lerp(foreground, endpoint, amount), background) >= target) {
            high = amount
        } else {
            low = amount
        }
    }
    return lerp(foreground, endpoint, high)
}

private fun contrastRatio(first: Color, second: Color): Float {
    val firstLuminance = luminance(first)
    val secondLuminance = luminance(second)
    return (maxOf(firstLuminance, secondLuminance) + 0.05f) /
        (minOf(firstLuminance, secondLuminance) + 0.05f)
}

private fun luminance(color: Color): Float {
    val srgb = color.convert(ColorSpaces.Srgb)
    fun linear(channel: Float): Float =
        if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * linear(srgb.red) + 0.7152f * linear(srgb.green) + 0.0722f * linear(srgb.blue)
}

// Keeps AMOLED mode true black without losing card edge legibility
private fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF090B0A)
)