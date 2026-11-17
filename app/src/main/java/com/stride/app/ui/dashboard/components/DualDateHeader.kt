package com.stride.app.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.DualDate
import com.stride.app.ui.format.LocalCalendarMode
import com.stride.app.ui.format.calendarLabel
import com.stride.app.ui.format.other
import com.stride.app.ui.format.primaryFull
import com.stride.app.ui.format.secondaryFull
import java.time.LocalTime
import java.util.Locale

// Greeting with the date in the primary calendar and the other calendar in a small pill
@Composable
fun GreetingHeader(name: String, date: DualDate?, modifier: Modifier = Modifier) {
    val mode = LocalCalendarMode.current
    val locale = Locale.getDefault()
    val hour = remember { LocalTime.now().hour }
    val greeting = stringResource(
        when (hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            in 17..21 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
    )
    val title = if (name.isBlank()) greeting else stringResource(R.string.greeting_name, greeting, name)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        if (date != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date.primaryFull(mode, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            val secondary = date.secondaryFull(mode, locale)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = calendarLabel(mode.other()) + "  " + (secondary ?: stringResource(R.string.date_bs_unavailable)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
