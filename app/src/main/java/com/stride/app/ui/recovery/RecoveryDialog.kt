package com.stride.app.ui.recovery

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R

// Shown over any screen and cannot be dismissed so the recording is never left half open
@Composable
fun RecoveryDialog(viewModel: RecoveryViewModel = hiltViewModel()) {
    val interrupted by viewModel.interrupted.collectAsStateWithLifecycle()
    // A recorder that died while the app stayed open is noticed on return
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.check() }
    if (!interrupted) return

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        shape = RoundedCornerShape(22.dp),
        title = { Text(text = stringResource(R.string.recovery_title)) },
        text = { Text(text = stringResource(R.string.recovery_body)) },
        confirmButton = {
            TextButton(onClick = viewModel::resume) {
                Text(text = stringResource(R.string.recovery_resume))
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::finish) {
                Text(text = stringResource(R.string.recovery_finish))
            }
        }
    )
}
