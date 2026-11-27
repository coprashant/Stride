package com.stride.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.stride.app.domain.model.AccentColor
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteContrastTest {

    @Test
    fun accentSchemesMeetAaContrastInLightDarkAndAmoledModes() {
        AccentColor.entries.forEach { accent ->
            listOf(false, true).forEach { dark ->
                listOf(false, true).filter { dark || !it }.forEach { amoled ->
                    val scheme = Palette.scheme(accent, dark, amoled)
                    assertRatio(scheme.primary, scheme.background, 4.5f, "$accent primary")
                    assertRatio(scheme.primary, scheme.surface, 4.5f, "$accent primary on surface")
                    assertRatio(scheme.secondary, scheme.background, 4.5f, "$accent secondary")
                    assertRatio(scheme.secondary, scheme.surface, 4.5f, "$accent secondary on surface")
                    assertRatio(scheme.tertiary, scheme.background, 4.5f, "$accent tertiary")
                    assertRatio(scheme.tertiary, scheme.surface, 4.5f, "$accent tertiary on surface")
                    assertRatio(scheme.onPrimary, scheme.primary, 4.5f, "$accent onPrimary")
                    assertRatio(scheme.onPrimaryContainer, scheme.primaryContainer, 4.5f, "$accent onPrimaryContainer")
                    assertRatio(scheme.onSecondary, scheme.secondary, 4.5f, "$accent onSecondary")
                    assertRatio(scheme.onSecondaryContainer, scheme.secondaryContainer, 4.5f, "$accent onSecondaryContainer")
                    assertRatio(scheme.onTertiary, scheme.tertiary, 4.5f, "$accent onTertiary")
                    assertRatio(scheme.onTertiaryContainer, scheme.tertiaryContainer, 4.5f, "$accent onTertiaryContainer")
                    assertRatio(scheme.error, scheme.background, 4.5f, "$accent error")
                    assertRatio(scheme.onError, scheme.error, 4.5f, "$accent onError")
                    assertRatio(scheme.onErrorContainer, scheme.errorContainer, 4.5f, "$accent onErrorContainer")
                    assertRatio(scheme.onSurface, scheme.surface, 4.5f, "$accent main text")
                    assertRatio(scheme.onSurfaceVariant, scheme.background, 4.5f, "$accent secondary text")
                    assertRatio(scheme.outlineVariant, scheme.background, 3f, "$accent divider")
                    assertRatio(scheme.outlineVariant, scheme.surface, 3f, "$accent divider on surface")
                }
            }
        }
    }

    @Test
    fun highContrastSchemesStrengthenTextAndDividers() {
        AccentColor.entries.forEach { accent ->
            listOf(false, true).forEach { dark ->
                val amoledModes = if (dark) listOf(false, true) else listOf(false)
                amoledModes.forEach { amoled ->
                    val scheme = Palette.scheme(accent, dark, amoled).withHighContrast()
                    assertRatio(scheme.primary, scheme.background, 7f, "$accent high contrast primary")
                    assertRatio(scheme.primary, scheme.surface, 7f, "$accent high contrast primary on surface")
                    assertRatio(scheme.tertiary, scheme.background, 7f, "$accent high contrast tertiary")
                    assertRatio(scheme.tertiary, scheme.surface, 7f, "$accent high contrast tertiary on surface")
                    assertRatio(scheme.onPrimary, scheme.primary, 7f, "$accent high contrast button text")
                    assertRatio(scheme.onPrimaryContainer, scheme.primaryContainer, 7f, "$accent high contrast active text")
                    assertRatio(scheme.onSecondaryContainer, scheme.secondaryContainer, 7f, "$accent high contrast secondary active text")
                    assertRatio(scheme.onTertiaryContainer, scheme.tertiaryContainer, 7f, "$accent high contrast tertiary active text")
                    assertRatio(scheme.onSurface, scheme.surface, 7f, "$accent high contrast main text")
                    assertRatio(scheme.onSurfaceVariant, scheme.surface, 7f, "$accent high contrast secondary text")
                    assertRatio(scheme.onErrorContainer, scheme.errorContainer, 7f, "$accent high contrast warning text")
                    assertRatio(scheme.outlineVariant, scheme.background, 4.5f, "$accent high contrast divider")
                    assertRatio(scheme.outlineVariant, scheme.surface, 4.5f, "$accent high contrast divider on surface")
                }
            }
        }
    }

    private fun assertRatio(foreground: Color, background: Color, minimum: Float, label: String) {
        assertTrue("$label contrast was ${ratio(foreground, background)}", ratio(foreground, background) >= minimum)
    }

    private fun ratio(first: Color, second: Color): Float {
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
}
