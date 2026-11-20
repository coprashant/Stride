package com.stride.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.LocalAppSettings
import com.stride.app.ui.format.LocalUnitSystem
import com.stride.app.ui.format.distanceUnitLabel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

// Single day data formatted for the bottom detail sheet
@Immutable
data class DayDetail(
    val date: LocalDate,
    val dateText: String,
    val steps: Int,
    val goal: Int,
    val isToday: Boolean
)

// Modal sheet displayed when tapping a weekly bar or calendar day
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(detail: DayDetail, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val units = LocalUnitSystem.current
    val profile = LocalAppSettings.current.profile
    val goal = detail.goal.coerceAtLeast(1)
    val reached = detail.steps >= goal
    val fraction = (detail.steps.toFloat() / goal).coerceIn(0f, 1f)
    val percent = (detail.steps * 100.0 / goal).roundToInt()

    val shown = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        shown.animateTo(fraction, tween(durationMillis = 650, easing = EaseOutCubic))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = colors.surfaceContainerLow,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.outlineVariant)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = detail.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface
                    )
                    Text(
                        text = detail.dateText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                if (detail.isToday) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = stringResource(R.string.day_detail_today),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = Formatters.groupedNumber(detail.steps.toLong()),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface
                    )
                    Text(
                        text = stringResource(R.string.ring_goal, Formatters.groupedNumber(goal.toLong())),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                val barColor = if (reached) colors.tertiary else colors.primary
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHighest.copy(alpha = 0.7f))
                        .drawBehind {
                            drawRoundRect(
                                color = barColor,
                                size = Size(size.width * shown.value, size.height),
                                cornerRadius = CornerRadius(size.height / 2f)
                            )
                        }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (reached) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = when {
                            reached -> stringResource(R.string.day_detail_reached)
                            detail.isToday -> stringResource(
                                R.string.today_remaining,
                                Formatters.groupedNumber((goal - detail.steps).toLong())
                            )
                            detail.steps <= 0 -> stringResource(R.string.day_detail_empty)
                            else -> stringResource(
                                R.string.day_detail_short,
                                Formatters.groupedNumber((goal - detail.steps).toLong())
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (reached) colors.tertiary else colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.day_detail_percent, Formatters.number(percent)),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (reached) colors.tertiary else colors.primary
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = stringResource(R.string.stat_distance),
                    value = Formatters.distanceValue(FitnessEstimator.distanceMeters(detail.steps, profile), units),
                    unit = distanceUnitLabel(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.stat_calories),
                    value = Formatters.groupedNumber(FitnessEstimator.calories(detail.steps, profile).toLong()),
                    unit = stringResource(R.string.unit_kcal),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}