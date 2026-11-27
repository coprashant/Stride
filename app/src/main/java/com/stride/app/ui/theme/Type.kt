package com.stride.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.stride.app.R
import com.stride.app.domain.model.AppFont

// Variable Plus Jakarta Sans bundled offline for Latin text
// Devanagari falls back to the platform font automatically
@OptIn(ExperimentalTextApi::class)
private fun variable(weight: Int): Font = Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

private val StrideFamily = FontFamily(
    variable(400),
    variable(500),
    variable(600),
    variable(700),
    variable(800)
)

fun strideTypography(font: AppFont, scale: Float = 1f): Typography {
    val family = if (font == AppFont.STRIDE) StrideFamily else FontFamily.Default
    val base = Typography()

    fun TextStyle.styled(
        weight: FontWeight? = null,
        size: Int? = null,
        line: Int? = null,
        spacing: Double? = null,
        tabular: Boolean = false
    ) = copy(
        fontFamily = family,
        fontWeight = weight ?: fontWeight,
        fontSize = size?.sp ?: fontSize,
        lineHeight = line?.sp ?: lineHeight,
        letterSpacing = spacing?.sp ?: letterSpacing,
        fontFeatureSettings = if (tabular) "tnum" else fontFeatureSettings
    )

    val typography = Typography(
        displayLarge = base.displayLarge.styled(FontWeight.ExtraBold, spacing = -1.2, tabular = true),
        displayMedium = base.displayMedium.styled(FontWeight.ExtraBold, size = 46, line = 52, spacing = -1.0, tabular = true),
        displaySmall = base.displaySmall.styled(FontWeight.Bold, spacing = -0.6, tabular = true),
        headlineLarge = base.headlineLarge.styled(FontWeight.Bold, spacing = -0.5, tabular = true),
        headlineMedium = base.headlineMedium.styled(FontWeight.Bold, spacing = -0.4, tabular = true),
        headlineSmall = base.headlineSmall.styled(FontWeight.Bold, size = 24, line = 30, spacing = -0.3, tabular = true),
        titleLarge = base.titleLarge.styled(FontWeight.Bold, size = 22, line = 28, spacing = -0.2),
        titleMedium = base.titleMedium.styled(FontWeight.SemiBold, size = 16, line = 22, spacing = 0.0),
        titleSmall = base.titleSmall.styled(FontWeight.SemiBold, line = 20, spacing = 0.05),
        bodyLarge = base.bodyLarge.styled(FontWeight.Normal, line = 24, spacing = 0.1),
        bodyMedium = base.bodyMedium.styled(FontWeight.Normal, line = 20, spacing = 0.15),
        bodySmall = base.bodySmall.styled(FontWeight.Normal, line = 16, spacing = 0.2),
        labelLarge = base.labelLarge.styled(FontWeight.SemiBold, line = 20, spacing = 0.1),
        labelMedium = base.labelMedium.styled(FontWeight.Medium, line = 16, spacing = 0.3),
        labelSmall = base.labelSmall.styled(FontWeight.Medium, line = 14, spacing = 0.35)
    )
    return if (scale == 1f) typography else typography.scaled(scale.coerceIn(1f, 1.3f))
}

private fun Typography.scaled(scale: Float): Typography = copy(
    displayLarge = displayLarge.scaled(scale),
    displayMedium = displayMedium.scaled(scale),
    displaySmall = displaySmall.scaled(scale),
    headlineLarge = headlineLarge.scaled(scale),
    headlineMedium = headlineMedium.scaled(scale),
    headlineSmall = headlineSmall.scaled(scale),
    titleLarge = titleLarge.scaled(scale),
    titleMedium = titleMedium.scaled(scale),
    titleSmall = titleSmall.scaled(scale),
    bodyLarge = bodyLarge.scaled(scale),
    bodyMedium = bodyMedium.scaled(scale),
    bodySmall = bodySmall.scaled(scale),
    labelLarge = labelLarge.scaled(scale),
    labelMedium = labelMedium.scaled(scale),
    labelSmall = labelSmall.scaled(scale)
)

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight
)