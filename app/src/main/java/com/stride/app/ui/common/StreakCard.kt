package com.stride.app.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.StreakDay
import com.stride.app.domain.model.StreakInfo
import com.stride.app.ui.format.Formatters
import java.time.format.TextStyle as DayNameStyle
import java.util.Locale

private val DotSize = 30.dp

@Composable
fun StreakCard(streak: StreakInfo, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val status = stringResource(
        when {
            streak.todayDone -> R.string.streak_status_done
            streak.current > 0 -> R.string.streak_status_pending
            else -> R.string.streak_hint
        }
    )

    StrideCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A fresh start once the data is loaded so only real changes animate
            key(streak.week.isNotEmpty()) {
                StreakHeader(streak = streak, status = status)
            }

            StreakWeekStrip(week = streak.week)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.streak_best),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = LocalContext.current.resources.getQuantityString(
                        R.plurals.streak_days,
                        streak.best,
                        Formatters.number(streak.best)
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StreakHeader(streak: StreakInfo, status: String) {
    val colors = MaterialTheme.colorScheme
    val numberColor by animateColorAsState(
        targetValue = if (streak.todayDone) colors.primary else colors.onSurface,
        animationSpec = tween(450),
        label = "streakNumberColor"
    )
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StreakFlame(lit = streak.todayDone, modifier = Modifier.size(60.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                RollingNumber(
                    value = streak.current,
                    style = MaterialTheme.typography.displaySmall,
                    color = numberColor
                )
                Text(
                    text = stringResource(R.string.streak_label),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

// Number that rolls up or down like a counter when it changes
@Composable
fun RollingNumber(value: Int, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            val direction = if (targetState >= initialState) 1 else -1
            (slideInVertically(spring(dampingRatio = 0.7f, stiffness = 320f)) { it * direction } + fadeIn(tween(220))) togetherWith
                (slideOutVertically(tween(220)) { -it * direction } + fadeOut(tween(160)))
        },
        label = "rollingNumber"
    ) { shown ->
        Text(text = Formatters.number(shown), style = style, color = color, maxLines = 1)
    }
}

// Seven day row where reached days fill with the accent color and join into one bar
@Composable
fun StreakWeekStrip(week: List<StreakDay>, modifier: Modifier = Modifier) {
    val locale = Locale.getDefault()
    val summary = stringResource(R.string.streak_week_summary, Formatters.number(week.count { it.met }))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clearAndSetSemantics { contentDescription = summary }
    ) {
        week.forEachIndexed { index, day ->
            WeekDot(
                met = day.met,
                label = day.date.dayOfWeek.getDisplayName(DayNameStyle.NARROW, locale),
                isToday = index == week.lastIndex,
                joinLeft = day.met && week.getOrNull(index - 1)?.met == true,
                joinRight = day.met && week.getOrNull(index + 1)?.met == true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WeekDot(
    met: Boolean,
    label: String,
    isToday: Boolean,
    joinLeft: Boolean,
    joinRight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val fill by animateFloatAsState(
        targetValue = if (met) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
        label = "weekDotFill"
    )
    val band = colors.primary.copy(alpha = 0.22f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else null,
            color = if (isToday) colors.primary else colors.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DotSize)
                .drawBehind {
                    val half = size.width / 2f
                    if (joinLeft) drawRect(color = band, size = Size(half, size.height))
                    if (joinRight) drawRect(color = band, topLeft = Offset(half, 0f), size = Size(half, size.height))
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(DotSize)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHighest)
                    .then(
                        if (isToday && !met) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier
                    )
            )
            Box(
                modifier = Modifier
                    .size(DotSize)
                    .graphicsLayer {
                        scaleX = fill
                        scaleY = fill
                        alpha = fill.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
