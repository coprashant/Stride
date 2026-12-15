package com.stride.app.ui.activities

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.ActivityType
import com.stride.app.ui.common.IconBadge
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StatTile
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.displayTitle
import com.stride.app.ui.format.distanceUnitLabel
import com.stride.app.ui.format.icon
import com.stride.app.ui.format.labelRes
import com.stride.app.ui.format.paceUnitLabel
import com.stride.app.ui.format.primaryMedium
import com.stride.app.ui.format.secondaryMedium
import com.stride.app.ui.format.speedUnitLabel
import java.util.Locale

@Composable
fun ActivitiesScreen(
    onOpenActivity: (Long) -> Unit,
    viewModel: ActivitiesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val units = LocalUnitSystem.current
    val colors = MaterialTheme.colorScheme
    val chipShape = RoundedCornerShape(12.dp)

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = NoInsets,
        topBar = { StrideTopBar(title = stringResource(R.string.activities_title)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Horizontal activity type filter bar
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allSelected = state.filter == null
                FilterChip(
                    selected = allSelected,
                    onClick = { viewModel.setFilter(null) },
                    shape = chipShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryContainer,
                        selectedLabelColor = colors.onPrimaryContainer
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = allSelected,
                        borderColor = colors.outlineVariant,
                        selectedBorderColor = colors.primary
                    ),
                    label = {
                        Text(
                            text = stringResource(R.string.activities_filter_all),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
                ActivityType.entries.forEach { type ->
                    val isSelected = state.filter == type
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setFilter(type) },
                        shape = chipShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryContainer,
                            selectedLabelColor = colors.onPrimaryContainer,
                            selectedLeadingIconColor = colors.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = colors.outlineVariant,
                            selectedBorderColor = colors.primary
                        ),
                        label = {
                            Text(
                                text = stringResource(type.labelRes()),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = type.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            if (state.activities.isEmpty() && !state.isLoading) {
                EmptyState()
            } else {
                Text(
                    text = LocalContext.current.resources.getQuantityString(
                        R.plurals.activities_summary,
                        state.activities.size,
                        state.activities.size,
                        Formatters.distanceValue(state.totalDistanceMeters, units) + " " + distanceUnitLabel()
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(state.activities, key = { _, activity -> activity.id }) { index, activity ->
                        Column {
                            ActivityCard(
                                activity = activity,
                                onClick = { onOpenActivity(activity.id) },
                                modifier = Modifier.animateItem()
                            )
                            if (index < state.activities.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 50.dp),
                                    color = colors.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconBadge(
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
            tint = colors.onPrimaryContainer,
            background = colors.primaryContainer,
            size = 68.dp
        )
        Text(
            text = stringResource(R.string.activities_empty_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(R.string.activities_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun ActivityCard(activity: Activity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val units = LocalUnitSystem.current
    val mode = LocalCalendarMode.current
    val locale = Locale.getDefault()
    val colors = MaterialTheme.colorScheme
    val primary = activity.date.primaryMedium(mode, locale)
    val secondary = activity.date.secondaryMedium(mode, locale)

    StrideCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = activity.type.icon(),
                    tint = colors.onPrimaryContainer,
                    background = colors.primaryContainer,
                    size = 38.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activity.displayTitle(context),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface
                    )
                    Text(
                        text = if (secondary != null) "$primary  |  $secondary" else primary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = stringResource(R.string.label_distance),
                    value = Formatters.distanceValue(activity.distanceMeters, units),
                    unit = distanceUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.label_time),
                    value = Formatters.duration(activity.elapsedMillis(0L)),
                    modifier = Modifier.weight(1f)
                )
                if (activity.type.usesPace) {
                    StatTile(
                        label = stringResource(R.string.label_pace),
                        value = Formatters.paceValue(activity.avgPaceSecPerKm, units),
                        unit = paceUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    StatTile(
                        label = stringResource(R.string.label_speed),
                        value = Formatters.speedValue(activity.avgSpeedMps, units),
                        unit = speedUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}