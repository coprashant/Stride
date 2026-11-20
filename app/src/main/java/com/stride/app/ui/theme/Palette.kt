package com.stride.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.stride.app.domain.model.AccentColor

// Builds balanced light and dark color schemes for a step counter UI
object Palette {

    private data class Seed(
        val lightPrimary: Color,
        val darkPrimary: Color,
        val lightTertiary: Color,
        val darkTertiary: Color
    )

    private val seeds = mapOf(
        AccentColor.TEAL to Seed(
            lightPrimary = Color(0xFF0F766E),
            darkPrimary = Color(0xFF2DD4BF),
            lightTertiary = Color(0xFFB45309),
            darkTertiary = Color(0xFFFBBF24)
        ),
        AccentColor.BLUE to Seed(
            lightPrimary = Color(0xFF1D4ED8),
            darkPrimary = Color(0xFF60A5FA),
            lightTertiary = Color(0xFF0E7490),
            darkTertiary = Color(0xFF38BDF8)
        ),
        AccentColor.PURPLE to Seed(
            lightPrimary = Color(0xFF6D28D9),
            darkPrimary = Color(0xFFA78BFA),
            lightTertiary = Color(0xFFBE185D),
            darkTertiary = Color(0xFFF472B6)
        ),
        AccentColor.ORANGE to Seed(
            lightPrimary = Color(0xFFC2410C),
            darkPrimary = Color(0xFFFB923C),
            lightTertiary = Color(0xFF0F766E),
            darkTertiary = Color(0xFF2DD4BF)
        ),
        AccentColor.ROSE to Seed(
            lightPrimary = Color(0xFFBE123C),
            darkPrimary = Color(0xFFFB7185),
            lightTertiary = Color(0xFF4338CA),
            darkTertiary = Color(0xFF818CF8)
        ),
        AccentColor.GREEN to Seed(
            lightPrimary = Color(0xFF15803D),
            darkPrimary = Color(0xFF4ADE80),
            lightTertiary = Color(0xFFB45309),
            darkTertiary = Color(0xFFFBBF24)
        )
    )

    fun swatch(accent: AccentColor): Color = seeds.getValue(accent).lightPrimary

    fun scheme(accent: AccentColor, dark: Boolean, amoled: Boolean): ColorScheme {
        val seed = seeds.getValue(accent)
        return if (dark) darkScheme(seed, amoled) else lightScheme(seed)
    }

    private fun mix(a: Color, b: Color, amount: Float): Color = lerp(a, b, amount)

    private fun lightScheme(seed: Seed): ColorScheme {
        val p = seed.lightPrimary
        val t = seed.lightTertiary
        val secondary = mix(LightMutedInk, p, 0.25f)

        return lightColorScheme(
            primary = p,
            onPrimary = Color.White,
            primaryContainer = mix(LightSurface, p, 0.14f),
            onPrimaryContainer = mix(LightInk, p, 0.35f),
            inversePrimary = seed.darkPrimary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = mix(LightSurface, secondary, 0.14f),
            onSecondaryContainer = LightInk,
            tertiary = t,
            onTertiary = Color.White,
            tertiaryContainer = mix(LightSurface, t, 0.14f),
            onTertiaryContainer = mix(LightInk, t, 0.30f),
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightCanvas,
            onSurface = LightInk,
            surfaceVariant = LightSubtleSurface,
            onSurfaceVariant = LightMutedInk,
            surfaceTint = p,
            inverseSurface = DarkInk,
            inverseOnSurface = LightCanvas,
            outline = LightOutline,
            outlineVariant = LightHairline,
            surfaceBright = LightSurface,
            surfaceDim = LightSubtleSurface,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = mix(LightCanvas, LightSurface, 0.5f),
            surfaceContainer = LightSurface,
            surfaceContainerHigh = mix(LightSurface, p, 0.05f),
            surfaceContainerHighest = mix(LightSurface, p, 0.09f)
        )
    }

    private fun darkScheme(seed: Seed, amoled: Boolean): ColorScheme {
        val p = seed.darkPrimary
        val t = seed.darkTertiary
        val secondary = mix(DarkMutedInk, p, 0.22f)
        val base = if (amoled) Color.Black else DarkCanvas
        val cardSurface = if (amoled) Color(0xFF090B0A) else DarkSurface
        val elevatedSurface = if (amoled) Color(0xFF121614) else DarkElevatedSurface

        return darkColorScheme(
            primary = p,
            onPrimary = Color(0xFF081210),
            primaryContainer = mix(DarkSurface, p, 0.22f),
            onPrimaryContainer = DarkInk,
            inversePrimary = seed.lightPrimary,
            secondary = secondary,
            onSecondary = Color(0xFF0E1211),
            secondaryContainer = mix(DarkSurface, secondary, 0.20f),
            onSecondaryContainer = DarkInk,
            tertiary = t,
            onTertiary = Color(0xFF120E08),
            tertiaryContainer = mix(DarkSurface, t, 0.20f),
            onTertiaryContainer = DarkInk,
            background = base,
            onBackground = DarkInk,
            surface = base,
            onSurface = DarkInk,
            surfaceVariant = elevatedSurface,
            onSurfaceVariant = DarkMutedInk,
            surfaceTint = p,
            inverseSurface = LightInk,
            inverseOnSurface = DarkInk,
            outline = DarkOutline,
            outlineVariant = DarkHairline,
            surfaceBright = elevatedSurface,
            surfaceDim = base,
            surfaceContainerLowest = if (amoled) Color.Black else mix(base, Color.Black, 0.35f),
            surfaceContainerLow = cardSurface,
            surfaceContainer = cardSurface,
            surfaceContainerHigh = elevatedSurface,
            surfaceContainerHighest = mix(elevatedSurface, p, 0.10f)
        )
    }
}