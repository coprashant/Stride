package com.stride.app.ui.dashboard.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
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
import com.stride.app.domain.model.DashboardMetric
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.distanceUnitLabel

@Composable
fun StatsRow(
    distanceMeters: Double,
    calories: Int,
    remainingSteps: Int,
    metricOrder: List<DashboardMetric>,
    visibleMetrics: Set<DashboardMetric>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val metrics = metricOrder.filter { it in visibleMetrics }
        .ifEmpty { DashboardMetric.entries.toList() }

    AnimatedContent(targetState = metrics, modifier = modifier, label = "dashboardMetricOrder") { shownMetrics ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            shownMetrics.forEach { metric ->
                when (metric) {
                    DashboardMetric.DISTANCE -> StatCard(
                        icon = Icons.Rounded.Straighten,
                        accentTint = colors.primary,
                        value = Formatters.distanceValue(distanceMeters, LocalUnitSystem.current),
                        label = stringResource(R.string.stat_distance) + " (" + distanceUnitLabel() + ")",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetric.CALORIES -> StatCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        accentTint = colors.tertiary,
                        value = Formatters.groupedNumber(calories.toLong()),
                        label = stringResource(R.string.stat_calories) + " (" + stringResource(R.string.unit_kcal) + ")",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetric.REMAINING -> StatCard(
                        icon = Icons.Rounded.Flag,
                        accentTint = colors.secondary,
                        value = Formatters.groupedNumber(remainingSteps.toLong()),
                        label = stringResource(R.string.stat_remaining),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    accentTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 2
        )
    }
}