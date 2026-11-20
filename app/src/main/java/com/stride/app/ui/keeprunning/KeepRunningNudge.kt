package com.stride.app.ui.keeprunning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.ui.common.IconBadge
import com.stride.app.ui.common.StrideCard

// Small dismissible card on the dashboard that points to the helper page
@Composable
fun KeepRunningNudge(
    kind: NudgeKind,
    onOpen: () -> Unit,
    onLater: () -> Unit,
    onNever: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (kind == NudgeKind.NONE) return
    val urgent = kind == NudgeKind.URGENT
    val container = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
    val content = if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer

    StrideCard(modifier = modifier.fillMaxWidth(), containerColor = container) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                IconBadge(
                    icon = if (urgent) Icons.Filled.Warning else Icons.Filled.BatteryAlert,
                    tint = content,
                    background = content.copy(alpha = 0.15f)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(if (urgent) R.string.nudge_urgent_title else R.string.nudge_suggest_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = content
                    )
                    Text(
                        text = stringResource(if (urgent) R.string.nudge_urgent_body else R.string.nudge_suggest_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = content
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onOpen) { Text(text = stringResource(R.string.nudge_fix)) }
                TextButton(onClick = onLater) { Text(text = stringResource(R.string.nudge_later), color = content) }
            }
            if (!urgent) {
                TextButton(onClick = onNever) {
                    Text(text = stringResource(R.string.nudge_never), color = content)
                }
            }
        }
    }
}
