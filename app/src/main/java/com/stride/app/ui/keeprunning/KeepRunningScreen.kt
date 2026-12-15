package com.stride.app.ui.keeprunning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.core.oem.Oem
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.permission.openAppSettings
import com.stride.app.ui.settings.ChoiceChips
import com.stride.app.ui.settings.ChoiceOption

@Composable
fun KeepRunningScreen(
    onBack: () -> Unit,
    viewModel: KeepRunningViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val oem = Oem.entries.firstOrNull { it.name == picked } ?: state.oem

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = NoInsets,
        topBar = {
            StrideTopBar(
                title = stringResource(R.string.keep_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.keep_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            StrideCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.keep_health_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (state.sensorAvailable) {
                        StatusRow(
                            ok = state.serviceRunning,
                            title = stringResource(R.string.keep_check_service),
                            subtitle = stringResource(
                                if (state.serviceRunning) R.string.keep_service_on else R.string.keep_service_off
                            ),
                            actionLabel = if (!state.serviceRunning && state.activityGranted) {
                                stringResource(R.string.keep_action_restart)
                            } else {
                                null
                            },
                            onAction = viewModel::restartService
                        )
                    }
                    StatusRow(
                        ok = state.activityGranted,
                        title = stringResource(R.string.keep_check_activity),
                        subtitle = stringResource(
                            if (state.activityGranted) R.string.keep_activity_on else R.string.keep_activity_off
                        ),
                        actionLabel = if (!state.activityGranted) stringResource(R.string.perm_open_settings) else null,
                        onAction = { openAppSettings(context) }
                    )
                    StatusRow(
                        ok = state.notificationsOn,
                        title = stringResource(R.string.keep_check_notifications),
                        subtitle = stringResource(
                            if (state.notificationsOn) R.string.keep_notifications_on else R.string.keep_notifications_off
                        ),
                        actionLabel = if (!state.notificationsOn) stringResource(R.string.perm_open_settings) else null,
                        onAction = { openAppSettings(context) }
                    )
                    StatusRow(
                        ok = state.batteryExempt,
                        title = stringResource(R.string.keep_check_battery),
                        subtitle = stringResource(
                            if (state.batteryExempt) R.string.keep_battery_on else R.string.keep_battery_off
                        ),
                        actionLabel = if (!state.batteryExempt) stringResource(R.string.keep_action_allow) else null,
                        onAction = { viewModel.requestExemption(context) }
                    )
                    StatusRow(
                        ok = state.recentKills == 0,
                        title = stringResource(R.string.keep_check_stops),
                        subtitle = if (state.recentKills == 0) {
                            stringResource(R.string.keep_stops_none)
                        } else {
                            LocalContext.current.resources.getQuantityString(
                                R.plurals.keep_stops_some,
                                state.recentKills,
                                Formatters.number(state.recentKills)
                            )
                        },
                        actionLabel = null,
                        onAction = {}
                    )
                }
            }

            StrideCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.keep_phone_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.keep_detected, state.deviceName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.keep_not_yours),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ChoiceChips(
                        options = Oem.entries.map { ChoiceOption(it, it.label) },
                        selected = oem,
                        onSelect = { picked = it.name }
                    )

                    oemSteps(oem).forEachIndexed { index, res ->
                        NumberedStep(number = index + 1, text = stringResource(res))
                    }

                    Button(
                        onClick = { viewModel.openBattery(context, oem) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(text = stringResource(R.string.keep_open_battery)) }

                    if (viewModel.hasAutostart(oem)) {
                        FilledTonalButton(
                            onClick = { viewModel.openAutostart(context, oem) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(text = stringResource(R.string.keep_open_autostart)) }
                    }
                    OutlinedButton(
                        onClick = { viewModel.openAppInfo(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(text = stringResource(R.string.keep_open_app_info)) }
                }
            }

            StrideCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.keep_tips_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.keep_tips_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.markDone()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(text = stringResource(R.string.keep_done)) }

            Spacer(modifier = Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

@Composable
private fun StatusRow(
    ok: Boolean,
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null) {
                TextButton(onClick = onAction) { Text(text = actionLabel) }
            }
        }
    }
}

@Composable
private fun NumberedStep(number: Int, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = Formatters.number(number),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun oemSteps(oem: Oem): List<Int> = when (oem) {
    Oem.XIAOMI -> listOf(R.string.keep_xiaomi_1, R.string.keep_xiaomi_2, R.string.keep_xiaomi_3, R.string.keep_xiaomi_4)
    Oem.SAMSUNG -> listOf(R.string.keep_samsung_1, R.string.keep_samsung_2, R.string.keep_samsung_3, R.string.keep_samsung_4)
    Oem.ONEPLUS -> listOf(R.string.keep_oneplus_1, R.string.keep_oneplus_2, R.string.keep_oneplus_3)
    Oem.OPPO, Oem.REALME -> listOf(R.string.keep_coloros_1, R.string.keep_coloros_2, R.string.keep_coloros_3)
    Oem.VIVO -> listOf(R.string.keep_vivo_1, R.string.keep_vivo_2, R.string.keep_vivo_3)
    Oem.HUAWEI, Oem.HONOR -> listOf(R.string.keep_huawei_1, R.string.keep_huawei_2, R.string.keep_huawei_3)
    Oem.TRANSSION -> listOf(R.string.keep_transsion_1, R.string.keep_transsion_2, R.string.keep_transsion_3)
    Oem.ASUS -> listOf(R.string.keep_asus_1, R.string.keep_asus_2, R.string.keep_asus_3)
    Oem.OTHER -> listOf(R.string.keep_stock_1, R.string.keep_stock_2, R.string.keep_stock_3)
}
