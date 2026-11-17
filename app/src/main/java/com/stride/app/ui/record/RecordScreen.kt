package com.stride.app.ui.record

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.domain.model.ActivityType
import com.stride.app.ui.common.Appear
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StatTile
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.distanceUnitLabel
import com.stride.app.ui.format.elevationUnitLabel
import com.stride.app.ui.format.icon
import com.stride.app.ui.format.labelRes
import com.stride.app.ui.format.paceUnitLabel
import com.stride.app.ui.format.speedUnitLabel
import com.stride.app.ui.map.MapAttribution
import com.stride.app.ui.map.RouteMapView
import com.stride.app.ui.permission.AccessState
import com.stride.app.ui.permission.openAppSettings
import com.stride.app.ui.permission.rememberStridePermissions

@Composable
fun RecordScreen(
    onActivitySaved: (Long) -> Unit,
    viewModel: RecordViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val permissions = rememberStridePermissions()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingStart by rememberSaveable { mutableStateOf(false) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }

    val locationGranted = permissions.location.status == AccessState.Granted
    val tooShortMessage = stringResource(R.string.record_too_short)
    val startFailedMessage = stringResource(R.string.record_start_failed)

    // The screen stays awake during a recording when the setting is on
    val keepAwake = state.isRecording && settings.keepScreenOn
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RecordEvent.Saved -> onActivitySaved(event.activityId)
                RecordEvent.Discarded -> snackbarHostState.showSnackbar(tooShortMessage)
                RecordEvent.StartFailed -> snackbarHostState.showSnackbar(startFailedMessage)
            }
        }
    }

    // Start recording after the location dialog returns with a grant
    LaunchedEffect(permissions.location.resultCount) {
        if (pendingStart) {
            pendingStart = false
            if (locationGranted) viewModel.start()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = NoInsets,
        topBar = { StrideTopBar(title = stringResource(R.string.record_title)) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Appear(index = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RouteMapView(
                        points = state.points,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                    MapAttribution()
                }
            }

            AnimatedContent(
                targetState = state.isRecording,
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 10 }) togetherWith
                        (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 10 })
                },
                label = "recordPanel"
            ) { recording ->
                if (recording) {
                    RecordingPanel(
                        state = state,
                        onPause = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.pause()
                        },
                        onResume = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.resume()
                        },
                        onFinish = { showFinishDialog = true }
                    )
                } else {
                    IdlePanel(
                        selected = state.selectedType,
                        locationAccess = permissions.location.status,
                        onSelect = viewModel::selectType,
                        onStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            when (permissions.location.status) {
                                AccessState.Granted -> viewModel.start()
                                AccessState.Denied -> {
                                    pendingStart = true
                                    permissions.location.request()
                                }
                                AccessState.PermanentlyDenied -> openAppSettings(context)
                            }
                        },
                        onOpenSettings = { openAppSettings(context) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text(text = stringResource(R.string.record_finish_title)) },
            text = { Text(text = stringResource(R.string.record_finish_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showFinishDialog = false
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.finish()
                }) {
                    Text(text = stringResource(R.string.record_finish))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun IdlePanel(
    selected: ActivityType,
    locationAccess: AccessState,
    onSelect: (ActivityType) -> Unit,
    onStart: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.record_choose_type),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ActivityType.entries.forEach { type ->
                TypeTile(
                    type = type,
                    selected = type == selected,
                    onClick = { onSelect(type) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(
            text = stringResource(R.string.record_idle_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (locationAccess == AccessState.PermanentlyDenied) {
            Text(
                text = stringResource(R.string.record_location_denied),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = onOpenSettings) {
                Text(text = stringResource(R.string.perm_open_settings))
            }
        }
        Button(
            onClick = onStart,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
            Text(
                text = stringResource(R.string.record_start),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun TypeTile(
    type: ActivityType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceContainer,
        tween(250),
        label = "typeTileContainer"
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        tween(250),
        label = "typeTileContent"
    )
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = type.icon(), contentDescription = null, tint = content)
        Text(
            text = stringResource(type.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun RecordingPanel(
    state: RecordUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit
) {
    val units = LocalUnitSystem.current
    val activity = state.activity ?: return
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StrideCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PulseDot(active = !state.isPaused)
                    Text(
                        text = stringResource(
                            if (state.isPaused) R.string.record_paused else R.string.record_recording
                        ) + "  |  " + stringResource(activity.type.labelRes()),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.isPaused) colors.tertiary else colors.primary
                    )
                }
                Text(
                    text = Formatters.duration(state.elapsedMillis),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTile(
                        label = stringResource(R.string.label_distance),
                        value = Formatters.distanceValue(activity.distanceMeters, units),
                        unit = distanceUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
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
                        label = stringResource(R.string.label_elevation),
                        value = Formatters.elevationValue(activity.elevationGainMeters, units),
                        unit = elevationUnitLabel(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.isPaused) {
                Button(
                    onClick = onResume,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                    Text(
                        text = stringResource(R.string.record_resume),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onPause,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Pause, contentDescription = null)
                    Text(
                        text = stringResource(R.string.record_pause),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Button(
                onClick = onFinish,
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
            ) {
                Icon(imageVector = Icons.Filled.Stop, contentDescription = null)
                Text(
                    text = stringResource(R.string.record_finish),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

// A small dot that pulses while the recording is running
@Composable
private fun PulseDot(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "recordDot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (active) 0.25f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "recordDotAlpha"
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary)
    )
}
