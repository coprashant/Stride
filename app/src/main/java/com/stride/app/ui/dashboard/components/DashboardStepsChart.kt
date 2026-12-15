package com.stride.app.ui.dashboard.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.DailySteps
import com.stride.app.domain.model.IntradayStepBucket

@Composable
fun DashboardStepsChart(
    showWeekly: Boolean,
    onShowWeeklyChange: (Boolean) -> Unit,
    intradayBuckets: List<IntradayStepBucket>,
    days: List<DailySteps>,
    goal: Int,
    showTable: Boolean,
    onShowTableChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onDayClick: (DailySteps) -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val title = stringResource(if (showWeekly) R.string.weekly_title else R.string.intraday_steps_title)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = stringResource(R.string.chart_range_menu_content_description)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.chart_today)) },
                        onClick = {
                            onShowWeeklyChange(false)
                            menuExpanded = false
                        },
                        trailingIcon = if (!showWeekly) {
                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.weekly_title)) },
                        onClick = {
                            onShowWeeklyChange(true)
                            menuExpanded = false
                        },
                        trailingIcon = if (showWeekly) {
                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        AnimatedContent(
            targetState = showWeekly,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
            label = "dashboardStepsRange"
        ) { weekly ->
            if (weekly) {
                WeeklyBarChart(
                    days = days,
                    goal = goal,
                    showTable = showTable,
                    onShowTableChange = onShowTableChange,
                    onDayClick = onDayClick
                )
            } else {
                IntradayStepsChart(buckets = intradayBuckets)
            }
        }
    }
}
