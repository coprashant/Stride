package com.stride.app.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import com.stride.app.R
import com.stride.app.domain.model.UnitSystem

val LocalUnitSystem = staticCompositionLocalOf { UnitSystem.METRIC }

@Composable
fun distanceUnitLabel(): String = stringResource(
    if (LocalUnitSystem.current == UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi
)

@Composable
fun paceUnitLabel(): String = stringResource(
    if (LocalUnitSystem.current == UnitSystem.METRIC) R.string.unit_per_km else R.string.unit_per_mi
)

@Composable
fun speedUnitLabel(): String = stringResource(
    if (LocalUnitSystem.current == UnitSystem.METRIC) R.string.unit_kmh else R.string.unit_mph
)

@Composable
fun elevationUnitLabel(): String = stringResource(
    if (LocalUnitSystem.current == UnitSystem.METRIC) R.string.unit_m else R.string.unit_ft
)
