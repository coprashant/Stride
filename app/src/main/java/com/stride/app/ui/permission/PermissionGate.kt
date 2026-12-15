package com.stride.app.ui.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

@Composable
fun rememberStridePermissions(): StridePermissions {
    val activity = rememberSinglePermission(
        permission = Manifest.permission.ACTIVITY_RECOGNITION,
        requiredFromSdk = Build.VERSION_CODES.Q
    )
    val notifications = rememberSinglePermission(
        permission = Manifest.permission.POST_NOTIFICATIONS,
        requiredFromSdk = Build.VERSION_CODES.TIRAMISU
    )
    val location = rememberLocationPermission()
    return StridePermissions(
        activityRecognition = activity,
        notifications = notifications,
        location = location
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun rememberSinglePermission(permission: String, requiredFromSdk: Int): PermissionInfo {
    var resultCount by rememberSaveable(permission) { mutableIntStateOf(0) }
    val state = rememberPermissionState(permission) { resultCount += 1 }
    val required = Build.VERSION.SDK_INT >= requiredFromSdk

    val status = when {
        !required -> AccessState.Granted
        state.status.isGranted -> AccessState.Granted
        state.status.shouldShowRationale -> AccessState.Denied
        resultCount > 0 -> AccessState.PermanentlyDenied
        else -> AccessState.Denied
    }

    return PermissionInfo(status = status, resultCount = resultCount) {
        if (required) state.launchPermissionRequest()
    }
}

// Android 12 and above needs fine and coarse requested together
@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun rememberLocationPermission(): PermissionInfo {
    var resultCount by rememberSaveable { mutableIntStateOf(0) }
    val state = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    ) { resultCount += 1 }

    // Only precise location counts because approximate fixes are dropped while recording
    val granted = state.permissions.any {
        it.permission == Manifest.permission.ACCESS_FINE_LOCATION && it.status.isGranted
    }
    val status = when {
        granted -> AccessState.Granted
        state.shouldShowRationale -> AccessState.Denied
        resultCount > 0 -> AccessState.PermanentlyDenied
        else -> AccessState.Denied
    }

    return PermissionInfo(status = status, resultCount = resultCount) {
        state.launchMultiplePermissionRequest()
    }
}

fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@Composable
fun PermissionCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onAction) {
                Text(text = actionLabel)
            }
        }
    }
}
