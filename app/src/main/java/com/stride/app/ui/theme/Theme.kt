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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.stride.app.domain.model.AppSettings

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
    val colorScheme: ColorScheme = if (useDynamic) {
        val context = LocalContext.current
        val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (darkTheme && settings.amoled) dynamic.toPureBlack() else dynamic
    } else {
        // Rebuild only when accent, theme brightness, or AMOLED mode changes
        remember(settings.accent, darkTheme, settings.amoled) {
            Palette.scheme(settings.accent, darkTheme, settings.amoled)
        }
    }
    val typography = remember(settings.font) { strideTypography(settings.font) }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = StrideShapes,
        content = content
    )
}

// Keeps AMOLED mode true black without losing card edge legibility
private fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF090B0A)
)