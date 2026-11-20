package com.stride.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.core.Constants
import com.stride.app.service.StepTrackingService
import com.stride.app.ui.common.Appear
import com.stride.app.ui.common.DayDetail
import com.stride.app.ui.common.DayDetailSheet
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StreakCard
import com.stride.app.ui.common.StreakCelebrationDialog
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.dashboard.components.GreetingHeader
import com.stride.app.ui.dashboard.components.StatsRow
import com.stride.app.ui.dashboard.components.StepProgressRing
import com.stride.app.ui.dashboard.components.WeeklyBarChart
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.primaryLong
import com.stride.app.ui.keeprunning.KeepRunningNudge
import com.stride.app.ui.permission.AccessState
import com.stride.app.ui.permission.PermissionCard
import com.stride.app.ui.permission.SensorUnavailableCard
import com.stride.app.ui.permission.openAppSettings
import com.stride.app.ui.permission.rememberStridePermissions
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    onOpenSettings: () -> Unit,
    onOpenKeepRunning: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nudge by viewModel.nudge.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val calendarMode = LocalCalendarMode.current
    val permissions = rememberStridePermissions()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Stored as epoch day so an open sheet survives configuration changes
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }

    var autoRequestedActivity by rememberSaveable { mutableStateOf(false) }
    var autoRequestedNotifications by rememberSaveable { mutableStateOf(false) }

    val activityGranted = permissions.activityRecognition.status == AccessState.Granted
    val trackingFailedMessage = stringResource(R.string.tracking_start_failed)

    LaunchedEffect(Unit) {
        if (!autoRequestedActivity && permissions.activityRecognition.status == AccessState.Denied) {
            autoRequestedActivity = true
            permissions.activityRecognition.request()
        }
    }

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

    // Restart step service on resume if stopped while app was backgrounded
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshNudge()
        if (activityGranted && state.sensorAvailable && !StepTrackingService.isRunning) {
            viewModel.startTracking()
        }
    }

    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = NoInsets,
        topBar = {
            StrideTopBar(
                title = stringResource(R.string.app_name),
                actions = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                colors.primary.copy(alpha = 0.06f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    StepProgressRing(
                                        steps = steps,
                                        goal = goal,
                                        modifier = Modifier.fillMaxWidth(0.72f)
                                    )
                                    GoalStatus(steps = steps, goal = goal)
                                }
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

            if (state.sensorAvailable && activityGranted) {
                KeepRunningNudge(
                    kind = nudge,
                    onOpen = onOpenKeepRunning,
                    onLater = { viewModel.snoozeNudge(nudge) },
                    onNever = viewModel::hideNudge
                )
            }

            Appear(index = 3) { StreakCard(streak = state.streak) }

            Appear(index = 4) {
                WeeklyBarChart(
                    days = state.weekly,
                    goal = goal,
                    onDayClick = { day -> selectedDay = day.date.ad.toEpochDay() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Sheet observes live state so today updates in real time while open
    val today = state.today
    val picked = selectedDay?.let { key -> state.weekly.firstOrNull { it.date.ad.toEpochDay() == key } }
    if (picked != null) {
        val isToday = picked.date.ad == today?.date?.ad
        val shown = today?.takeIf { isToday } ?: picked
        DayDetailSheet(
            detail = DayDetail(
                date = shown.date.ad,
                dateText = shown.date.primaryLong(calendarMode, Locale.getDefault()),
                steps = shown.steps,
                goal = shown.goal,
                isToday = isToday
            ),
            onDismiss = { selectedDay = null }
        )
    }

    celebration?.let { streak ->
        // Short delay lets the dashboard settle before showing celebration
        var ready by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(CELEBRATION_DELAY_MILLIS)
            ready = true
        }
        if (ready) {
            StreakCelebrationDialog(streak = streak, onDismiss = viewModel::onStreakCelebrated)
        }
    }
}

private const val CELEBRATION_DELAY_MILLIS = 700L

@Composable
private fun GoalStatus(steps: Int, goal: Int) {
    val colors = MaterialTheme.colorScheme
    val reached = steps >= goal
    val containerColor = if (reached) {
        colors.tertiaryContainer
    } else {
        colors.surfaceContainerHigh
    }
    val contentColor = if (reached) {
        colors.onTertiaryContainer
    } else {
        colors.onSurfaceVariant
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (reached) {
                colors.tertiary.copy(alpha = 0.35f)
            } else {
                colors.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (reached) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.tertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (reached) {
                    stringResource(R.string.today_goal_reached)
                } else {
                    stringResource(R.string.today_remaining, Formatters.groupedNumber((goal - steps).toLong()))
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = contentColor
            )
        }
    }
}