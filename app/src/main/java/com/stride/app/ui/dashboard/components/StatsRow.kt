package com.stride.app.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.ui.common.IconBadge
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.distanceUnitLabel

@Composable
fun StatsRow(
    distanceMeters: Double,
    calories: Int,
    remainingSteps: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            icon = Icons.Filled.Straighten,
            iconTint = colors.primary,
            iconBackground = colors.primaryContainer,
            value = Formatters.distanceValue(distanceMeters, LocalUnitSystem.current),
            label = stringResource(R.string.stat_distance) + " (" + distanceUnitLabel() + ")",
            modifier = Modifier.weight(1f)
        )
        StatCard(
            icon = Icons.Filled.LocalFireDepartment,
            iconTint = colors.tertiary,
            iconBackground = colors.tertiaryContainer,
            value = Formatters.groupedNumber(calories.toLong()),
            label = stringResource(R.string.stat_calories) + " (" + stringResource(R.string.unit_kcal) + ")",
            modifier = Modifier.weight(1f)
        )
        StatCard(
            icon = Icons.Filled.Flag,
            iconTint = colors.secondary,
            iconBackground = colors.secondaryContainer,
            value = Formatters.groupedNumber(remainingSteps.toLong()),
            label = stringResource(R.string.stat_remaining),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    StrideCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconBadge(icon = icon, tint = iconTint, background = iconBackground, size = 36.dp)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}
