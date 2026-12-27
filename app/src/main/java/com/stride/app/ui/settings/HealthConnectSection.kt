package com.stride.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.stride.app.R
import com.stride.app.data.health.HealthConnectAvailability
import com.stride.app.data.health.HealthConnectPermissions
import com.stride.app.ui.health.HealthConnectIntents
import kotlinx.coroutines.launch

@Composable
fun HealthConnectSection(
    state: HealthConnectUiState?,
    snackbar: SnackbarHostState,
    onPermissionsResult: (Set<String>) -> Unit,
    onDisable: () -> Unit,
    onResume: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deniedText = stringResource(R.string.health_connect_denied)
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        onPermissionsResult(granted)
        if (granted.isEmpty()) scope.launch { snackbar.showSnackbar(deniedText) }
    }
    // Access is changed inside Health Connect so it is checked again when the user comes back
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onResume() }

    SettingsSection(stringResource(R.string.health_connect_title), Icons.Filled.Favorite) {
        if (state == null) return@SettingsSection
        val actionShape = RoundedCornerShape(14.dp)
        val available = state.availability == HealthConnectAvailability.AVAILABLE

        Text(
            text = stringResource(R.string.health_connect_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SwitchRow(
            title = stringResource(R.string.health_connect_switch),
            subtitle = stringResource(
                when {
                    state.availability == HealthConnectAvailability.NOT_INSTALLED ->
                        R.string.health_connect_sub_missing
                    state.availability == HealthConnectAvailability.UPDATE_REQUIRED ->
                        R.string.health_connect_sub_update
                    !state.enabled -> R.string.health_connect_sub_off
                    state.hasAccess -> R.string.health_connect_sub_on
                    else -> R.string.health_connect_sub_no_access
                }
            ),
            checked = state.enabled,
            onCheckedChange = { wanted ->
                when {
                    !wanted -> onDisable()
                    available -> permissionLauncher.launch(HealthConnectPermissions.all)
                    else -> HealthConnectIntents.openStore(context)
                }
            }
        )
        if (!available) {
            Button(
                onClick = { HealthConnectIntents.openStore(context) },
                shape = actionShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.health_connect_get))
            }
        } else {
            if (state.enabled && !state.hasAccess) {
                Button(
                    onClick = { permissionLauncher.launch(HealthConnectPermissions.all) },
                    shape = actionShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.health_connect_allow))
                }
            }
            OutlinedButton(
                onClick = { HealthConnectIntents.openHealthConnect(context) },
                shape = actionShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.health_connect_open))
            }
        }
        Text(
            text = stringResource(R.string.health_connect_off_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
