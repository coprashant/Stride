package com.stride.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.StreakInfo
import com.stride.app.ui.format.Formatters

@Composable
fun StreakCard(streak: StreakInfo, modifier: Modifier = Modifier) {
    StrideCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = Icons.Filled.LocalFireDepartment,
                    tint = MaterialTheme.colorScheme.tertiary,
                    background = MaterialTheme.colorScheme.tertiaryContainer
                )
                Text(
                    text = stringResource(R.string.streak_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatTile(
                    label = stringResource(R.string.streak_current),
                    value = stringResource(R.string.streak_days, Formatters.number(streak.current)),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.streak_best),
                    value = stringResource(R.string.streak_days, Formatters.number(streak.best)),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.streak_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
