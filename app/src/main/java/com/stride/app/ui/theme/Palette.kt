package com.stride.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.stride.app.domain.model.AccentColor

// Builds complete color schemes from one seed color per accent
// Every surface role is set so no default purple tint leaks into the app
object Palette {

    private data class Seed(val primary: Color, val tertiary: Color)

    private val seeds = mapOf(
        AccentColor.TEAL to Seed(Color(0xFF16806C), Color(0xFFE08A1E)),
        AccentColor.BLUE to Seed(Color(0xFF2563EB), Color(0xFF0E9AA7)),
        AccentColor.PURPLE to Seed(Color(0xFF7C3AED), Color(0xFFDB2777)),
        AccentColor.ORANGE to Seed(Color(0xFFC2410C), Color(0xFF0E7490)),
        AccentColor.ROSE to Seed(Color(0xFFE11D48), Color(0xFF5B5BD6)),
        AccentColor.GREEN to Seed(Color(0xFF15803D), Color(0xFFD97706))
    )

    // Main color shown in the accent picker
    fun swatch(accent: AccentColor): Color = seeds.getValue(accent).primary

    fun scheme(accent: AccentColor, dark: Boolean, amoled: Boolean): ColorScheme {
        val seed = seeds.getValue(accent)
        return if (dark) darkScheme(seed, amoled) else lightScheme(seed)
    }

    private fun mix(a: Color, b: Color, amount: Float): Color = lerp(a, b, amount)

    private fun lightScheme(seed: Seed): ColorScheme {
        val p = seed.primary
        val t = seed.tertiary
        val white = Color.White
        val black = Color.Black
        val ink = mix(Color(0xFF16191A), p, 0.06f)
        val secondary = mix(p, Color(0xFF6B7280), 0.55f)
        val base = mix(white, p, 0.035f)

        return lightColorScheme(
            primary = p,
            onPrimary = white,
            primaryContainer = mix(white, p, 0.20f),
            onPrimaryContainer = mix(black, p, 0.45f),
            inversePrimary = mix(p, white, 0.5f),
            secondary = secondary,
            onSecondary = white,
            secondaryContainer = mix(white, secondary, 0.20f),
            onSecondaryContainer = mix(black, secondary, 0.45f),
            tertiary = t,
            onTertiary = white,
            tertiaryContainer = mix(white, t, 0.24f),
            onTertiaryContainer = mix(black, t, 0.45f),
            background = base,
            onBackground = ink,
            surface = base,
            onSurface = ink,
            surfaceVariant = mix(white, p, 0.10f),
            onSurfaceVariant = mix(Color(0xFF4B5563), p, 0.15f),
            surfaceTint = p,
            inverseSurface = Color(0xFF2B2F31),
            inverseOnSurface = Color(0xFFF1F3F3),
            outline = mix(Color(0xFF7B8794), p, 0.2f),
            outlineVariant = mix(white, p, 0.22f),
            surfaceBright = base,
            surfaceDim = mix(white, p, 0.10f),
            surfaceContainerLowest = white,
            surfaceContainerLow = mix(white, p, 0.03f),
            surfaceContainer = mix(white, p, 0.055f),
            surfaceContainerHigh = mix(white, p, 0.08f),
            surfaceContainerHighest = mix(white, p, 0.105f)
        )
    }

    private fun darkScheme(seed: Seed, amoled: Boolean): ColorScheme {
        val s = seed.primary
        val white = Color.White
        val black = Color.Black
        val p = mix(s, white, 0.42f)
        val t = mix(seed.tertiary, white, 0.30f)
        val secondary = mix(p, Color(0xFFB4BCBE), 0.55f)
        val base = if (amoled) black else mix(Color(0xFF0F1212), s, 0.08f)
        val ink = mix(Color(0xFFE6E9E8), s, 0.05f)

        return darkColorScheme(
            primary = p,
            onPrimary = mix(black, s, 0.30f),
            primaryContainer = mix(black, s, 0.45f),
            onPrimaryContainer = mix(white, s, 0.18f),
            inversePrimary = s,
            secondary = secondary,
            onSecondary = mix(black, secondary, 0.25f),
            secondaryContainer = mix(black, secondary, 0.35f),
            onSecondaryContainer = mix(white, secondary, 0.2f),
            tertiary = t,
            onTertiary = mix(black, t, 0.25f),
            tertiaryContainer = mix(black, t, 0.40f),
            onTertiaryContainer = mix(white, t, 0.2f),
            background = base,
            onBackground = ink,
            surface = base,
            onSurface = ink,
            surfaceVariant = mix(base, s, 0.20f),
            onSurfaceVariant = mix(Color(0xFFB4BCBE), s, 0.10f),
            surfaceTint = p,
            inverseSurface = Color(0xFFE2E6E5),
            inverseOnSurface = Color(0xFF2B2F31),
            outline = mix(Color(0xFF8A9496), s, 0.15f),
            outlineVariant = mix(base, s, 0.30f),
            surfaceBright = mix(base, s, 0.20f),
            surfaceDim = base,
            surfaceContainerLowest = if (amoled) black else mix(base, black, 0.35f),
            surfaceContainerLow = mix(base, s, 0.06f),
            surfaceContainer = mix(base, s, 0.10f),
            surfaceContainerHigh = mix(base, s, 0.14f),
            surfaceContainerHighest = mix(base, s, 0.18f)
        )
    }
}
