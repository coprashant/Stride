package com.stride.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.stride.app.R
import com.stride.app.domain.model.AppFont

// Plus Jakarta Sans is bundled as a variable font so it works offline
// Devanagari text falls back to the system font automatically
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

fun strideTypography(font: AppFont): Typography {
    val family = if (font == AppFont.STRIDE) StrideFamily else FontFamily.Default
    val base = Typography()

    fun TextStyle.styled(weight: FontWeight? = null, size: Int? = null, line: Int? = null, spacing: Double? = null) = copy(
        fontFamily = family,
        fontWeight = weight ?: fontWeight,
        fontSize = size?.sp ?: fontSize,
        lineHeight = line?.sp ?: lineHeight,
        letterSpacing = spacing?.sp ?: letterSpacing
    )

    return Typography(
        displayLarge = base.displayLarge.styled(FontWeight.ExtraBold),
        displayMedium = base.displayMedium.styled(FontWeight.ExtraBold, size = 46, line = 52, spacing = -1.0),
        displaySmall = base.displaySmall.styled(FontWeight.Bold),
        headlineLarge = base.headlineLarge.styled(FontWeight.Bold),
        headlineMedium = base.headlineMedium.styled(FontWeight.Bold),
        headlineSmall = base.headlineSmall.styled(FontWeight.Bold, size = 24, line = 30),
        titleLarge = base.titleLarge.styled(FontWeight.Bold, size = 22),
        titleMedium = base.titleMedium.styled(FontWeight.SemiBold, size = 16, line = 22),
        titleSmall = base.titleSmall.styled(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.styled(FontWeight.Normal),
        bodyMedium = base.bodyMedium.styled(FontWeight.Normal),
        bodySmall = base.bodySmall.styled(FontWeight.Normal),
        labelLarge = base.labelLarge.styled(FontWeight.SemiBold),
        labelMedium = base.labelMedium.styled(FontWeight.Medium),
        labelSmall = base.labelSmall.styled(FontWeight.Medium)
    )
}
