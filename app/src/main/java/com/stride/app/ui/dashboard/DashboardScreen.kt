package com.stride.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.core.Constants
import com.stride.app.ui.common.Appear
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.common.StreakCard
import com.stride.app.ui.dashboard.components.GreetingHeader
import com.stride.app.ui.dashboard.components.StatsRow
import com.stride.app.ui.dashboard.components.StepProgressRing
import com.stride.app.ui.dashboard.components.WeeklyBarChart
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.permission.AccessState
import com.stride.app.ui.permission.PermissionCard
import com.stride.app.ui.permission.SensorUnavailableCard
import com.stride.app.ui.permission.openAppSettings
import com.stride.app.ui.permission.rememberStridePermissions

@Composable
fun DashboardScreen(
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val permissions = rememberStridePermissions()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var autoRequestedActivity by rememberSaveable { mutableStateOf(false) }
    var autoRequestedNotifications by rememberSaveable { mutableStateOf(false) }

    val activityGranted = permissions.activityRecognition.status == AccessState.Granted
    val trackingFailedMessage = stringResource(R.string.tracking_start_failed)

    // Ask for activity permission once when the screen opens
    LaunchedEffect(Unit) {
        if (!autoRequestedActivity && permissions.activityRecognition.status == AccessState.Denied) {
            autoRequestedActivity = true
            permissions.activityRecognition.request()
        }
    }

    // Start counting as soon as permission is granted and then ask for notifications
    LaunchedEffect(activityGranted) {
        if (activityGranted) {
            if (state.sensorAvailable && !viewModel.startTracking()) {
                snackbarHostState.showSnackbar(trackingFailedMessage)
            }
            if (!autoRequestedNotifications && permissions.notifications.status == AccessState.Denied) {
                autoRequestedNotifications = true
                permissions.notifications.request()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = NoInsets,
        topBar = {
            StrideTopBar(
                title = stringResource(R.string.app_name),
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings)
                        )
                    }
                }
            )
        },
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
                GreetingHeader(name = settings.displayName, date = state.today?.date)
            }

            val today = state.today
            val steps = today?.steps ?: 0
            val goal = today?.goal ?: Constants.DEFAULT_GOAL

            when {
                !state.sensorAvailable -> Appear(index = 1) { SensorUnavailableCard() }

                permissions.activityRecognition.status != AccessState.Granted -> Appear(index = 1) {
                    val permanent = permissions.activityRecognition.status == AccessState.PermanentlyDenied
                    PermissionCard(
                        title = stringResource(R.string.perm_activity_title),
                        body = stringResource(
                            if (permanent) R.string.perm_activity_denied else R.string.perm_activity_rationale
                        ),
                        actionLabel = stringResource(
                            if (permanent) R.string.perm_open_settings else R.string.perm_allow
                        ),
                        onAction = {
                            if (permanent) openAppSettings(context) else permissions.activityRecognition.request()
                        }
                    )
                }

                else -> {
                    Appear(index = 1) {
                        StrideCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                StepProgressRing(
                                    steps = steps,
                                    goal = goal,
                                    modifier = Modifier.fillMaxWidth(0.78f)
                                )
                                GoalStatus(steps = steps, goal = goal)
                            }
                        }
                    }
                    Appear(index = 2) {
                        StatsRow(
                            distanceMeters = state.distanceMeters,
                            calories = state.calories,
                            remainingSteps = (goal - steps).coerceAtLeast(0)
                        )
                    }
                }
            }

            if (state.sensorAvailable && activityGranted &&
                permissions.notifications.status != AccessState.Granted
            ) {
                val permanent = permissions.notifications.status == AccessState.PermanentlyDenied
                PermissionCard(
                    title = stringResource(R.string.perm_notif_title),
                    body = stringResource(
                        if (permanent) R.string.perm_notif_denied else R.string.perm_notif_rationale
                    ),
                    actionLabel = stringResource(
                        if (permanent) R.string.perm_open_settings else R.string.perm_allow
                    ),
                    onAction = {
                        if (permanent) openAppSettings(context) else permissions.notifications.request()
                    }
                )
            }

            Appear(index = 3) { StreakCard(streak = state.streak) }

            Appear(index = 4) { WeeklyBarChart(days = state.weekly, goal = goal) }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GoalStatus(steps: Int, goal: Int) {
    if (steps >= goal) {
        androidx.compose.foundation.layout.Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary
            )
            Text(
                text = stringResource(R.string.today_goal_reached),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    } else {
        Text(
            text = stringResource(R.string.today_remaining, Formatters.groupedNumber((goal - steps).toLong())),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
