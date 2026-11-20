package com.stride.app.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.UnitSystem
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StatTile
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.primaryFull
import com.stride.app.ui.format.secondaryFull
import com.stride.app.ui.map.MapAttribution
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.displayTitle
import com.stride.app.ui.format.distanceUnitLabel
import com.stride.app.ui.format.elevationUnitLabel
import com.stride.app.ui.format.labelRes
import com.stride.app.ui.format.paceUnitLabel
import com.stride.app.ui.format.speedUnitLabel
import com.stride.app.ui.map.RouteMapView
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailScreen(
    onBack: () -> Unit,
    onOpenShareCard: (Long) -> Unit,
    viewModel: ActivityDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val units = LocalUnitSystem.current
    val snackbarHostState = remember { SnackbarHostState() }

    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val gpxChooser = stringResource(R.string.detail_gpx_chooser)
    val exportFailed = stringResource(R.string.detail_export_failed)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is DetailEvent.ShareGpx -> ShareUtils.shareGpx(context, event.file, gpxChooser)
                DetailEvent.ExportFailed -> snackbarHostState.showSnackbar(exportFailed)
                DetailEvent.Deleted -> onBack()
            }
        }
    }

    val activity = state.activity

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            StrideTopBar(
                title = activity?.displayTitle(context).orEmpty(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (activity != null) {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.action_more)
                            )
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.action_rename)) },
                                onClick = {
                                    menuOpen = false
                                    showRename = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.action_share)) },
                                onClick = {
                                    menuOpen = false
                                    ShareUtils.shareText(
                                        context,
                                        shareSummary(context, activity, units),
                                        context.getString(R.string.detail_share_chooser)
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.share_card_action)) },
                                onClick = {
                                    menuOpen = false
                                    onOpenShareCard(activity.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.action_export_gpx)) },
                                onClick = {
                                    menuOpen = false
                                    viewModel.exportGpx()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.action_delete)) },
                                onClick = {
                                    menuOpen = false
                                    showDelete = true
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (activity == null) {
            if (!state.isLoading) {
                Text(
                    text = stringResource(R.string.detail_not_found),
                    modifier = Modifier
                        .padding(padding)
                        .padding(24.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DateLine(activity)

                RouteMapView(
                    points = state.points,
                    fitRoute = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                MapAttribution()

                FilledTonalButton(
                    onClick = { onOpenShareCard(activity.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.share_card_action),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                StatsGrid(activity = activity, units = units)

                if (state.elevation.size >= 2) {
                    SectionCard(title = stringResource(R.string.detail_elevation)) {
                        ElevationChart(samples = state.elevation)
                    }
                }

                if (state.splits.isNotEmpty()) {
                    SectionCard(title = stringResource(R.string.detail_splits)) {
                        SplitsTable(splits = state.splits, units = units)
                    }
                }

                Spacer(modifier = Modifier.navigationBarsPadding().height(16.dp))
            }
        }
    }

    if (showRename && activity != null) {
        RenameDialog(
            initial = activity.displayTitle(context),
            onDismiss = { showRename = false },
            onConfirm = {
                viewModel.rename(it)
                showRename = false
            }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(text = stringResource(R.string.detail_delete_title)) },
            text = { Text(text = stringResource(R.string.detail_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    viewModel.delete()
                }) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private fun shareSummary(context: android.content.Context, activity: Activity, units: UnitSystem): String {
    val distance = Formatters.distanceValue(activity.distanceMeters, units) + " " +
            context.getString(if (units == UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi)
    val time = Formatters.duration(activity.movingTimeMillis)
    val pace = if (activity.type.usesPace) {
        Formatters.paceValue(activity.avgPaceSecPerKm, units) + " " +
                context.getString(if (units == UnitSystem.METRIC) R.string.unit_per_km else R.string.unit_per_mi)
    } else {
        Formatters.speedValue(activity.avgSpeedMps, units) + " " +
                context.getString(if (units == UnitSystem.METRIC) R.string.unit_kmh else R.string.unit_mph)
    }
    return context.getString(R.string.detail_share_text, activity.displayTitle(context), distance, time, pace)
}

@Composable
private fun DateLine(activity: Activity) {
    val mode = LocalCalendarMode.current
    val locale = Locale.getDefault()
    val primary = activity.date.primaryFull(mode, locale)
    val secondary = activity.date.secondaryFull(mode, locale)
    Column {
        Text(
            text = stringResource(activity.type.labelRes()) + "  |  " + primary,
            style = MaterialTheme.typography.bodyMedium
        )
        if (secondary != null) {
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatsGrid(activity: Activity, units: UnitSystem) {
    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.label_distance),
                    value = Formatters.distanceValue(activity.distanceMeters, units),
                    unit = distanceUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.label_moving_time),
                    value = Formatters.duration(activity.movingTimeMillis),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (activity.type.usesPace) {
                    StatTile(
                        label = stringResource(R.string.label_avg_pace),
                        value = Formatters.paceValue(activity.avgPaceSecPerKm, units),
                        unit = paceUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    StatTile(
                        label = stringResource(R.string.label_avg_speed),
                        value = Formatters.speedValue(activity.avgSpeedMps, units),
                        unit = speedUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                }
                StatTile(
                    label = stringResource(R.string.label_elapsed_time),
                    value = Formatters.duration(activity.elapsedMillis(0L)),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.label_elevation),
                    value = Formatters.elevationValue(activity.elevationGainMeters, units),
                    unit = elevationUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.label_max_speed),
                    value = Formatters.speedValue(activity.maxSpeedMps, units),
                    unit = speedUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
            }
            StatTile(
                label = stringResource(R.string.label_calories),
                value = Formatters.groupedNumber(activity.caloriesKcal.toLong()),
                unit = stringResource(R.string.unit_kcal)
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SplitsTable(splits: List<com.stride.app.domain.model.Split>, units: UnitSystem) {
    val fastest = splits.filter { it.distanceMeters >= Formatters.splitMeters(units) * 0.99 }
        .mapNotNull { it.paceSecPerKm }
        .minOrNull()

    Column {
        Row(Modifier.fillMaxWidth()) {
            HeaderCell(
                stringResource(if (units == UnitSystem.METRIC) R.string.split_header_km else R.string.split_header_mi),
                Modifier.weight(1f)
            )
            HeaderCell(stringResource(R.string.split_header_pace) + " " + paceUnitLabel(), Modifier.weight(2f))
            HeaderCell(stringResource(R.string.split_header_time), Modifier.weight(1.5f))
        }
        HorizontalDivider()
        splits.forEach { split ->
            val isFastest = fastest != null && split.paceSecPerKm == fastest
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = Formatters.number(split.index),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = Formatters.paceValue(split.paceSecPerKm, units),
                    modifier = Modifier.weight(2f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isFastest) FontWeight.Bold else FontWeight.Normal,
                    color = if (isFastest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = Formatters.duration(split.durationMillis),
                    modifier = Modifier.weight(1.5f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(bottom = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.detail_rename_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(60) },
                label = { Text(text = stringResource(R.string.detail_rename_label)) },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}