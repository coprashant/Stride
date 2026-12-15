package com.stride.app.ui.dashboard.components

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.IntradayStepBucket
import com.stride.app.ui.format.Formatters
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private const val SLOT_COUNT = 12
private val BarAreaHeight = 104.dp

@Composable
fun IntradayStepsChart(
    buckets: List<IntradayStepBucket>,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val zone = ZoneId.systemDefault()
    val today = remember(nowMillis, zone) { Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate() }
    val activeSlot = Instant.ofEpochMilli(nowMillis).atZone(zone).hour / 2
    val context = LocalContext.current
    val is24Hour = AndroidDateFormat.is24HourFormat(context)
    var selectedSlot by remember(today, activeSlot) { mutableIntStateOf(activeSlot) }
    val bucketByHour = remember(buckets) { buckets.associateBy { it.startHour } }
    val firstTrackedSlot = buckets.minOfOrNull { it.startHour / 2 } ?: SLOT_COUNT
    val maxSteps = buckets.maxOfOrNull { it.steps }?.coerceAtLeast(1L) ?: 1L
    val colors = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    val readoutRange = slotRange(selectedSlot, locale, is24Hour)
    val selectedBucket = bucketByHour[selectedSlot * 2]
    val selectedIsObserved = selectedSlot >= firstTrackedSlot && selectedSlot <= activeSlot
    val readout = if (selectedIsObserved) {
        stringResource(
            R.string.intraday_slot_readout,
            readoutRange.first,
            readoutRange.second,
            Formatters.groupedNumber(selectedBucket?.steps ?: 0L)
        )
    } else {
        stringResource(R.string.intraday_slot_empty_readout, readoutRange.first, readoutRange.second)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = readout,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarAreaHeight)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = colors.outlineVariant,
                    start = androidx.compose.ui.geometry.Offset(0f, size.height - 1.dp.toPx()),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height - 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeSlot) {
                        fun selectAt(x: Float) {
                            val slot = (x / size.width * SLOT_COUNT).toInt().coerceIn(0, SLOT_COUNT - 1)
                            if (slot <= activeSlot) selectedSlot = slot
                        }
                        detectDragGestures(
                            onDragStart = { selectAt(it.x) },
                            onDrag = { change, _ ->
                                selectAt(change.position.x)
                                change.consume()
                            }
                        )
                    },
                verticalAlignment = Alignment.Bottom
            ) {
                repeat(SLOT_COUNT) { index ->
                    val startHour = index * 2
                    val steps = bucketByHour[startHour]?.steps ?: 0L
                    val isFuture = index > activeSlot
                    val isCurrent = index == activeSlot
                    val isObserved = index >= firstTrackedSlot && !isFuture
                    val isSelected = index == selectedSlot
                    val range = slotRange(index, locale, is24Hour)
                    val accessibility = if (isObserved) {
                        stringResource(
                            R.string.intraday_slot_accessibility,
                            range.first,
                            range.second,
                            Formatters.groupedNumber(steps)
                        )
                    } else {
                        stringResource(R.string.intraday_slot_empty_accessibility, range.first, range.second)
                    }
                    val barHeight = if (!isObserved || steps == 0L) {
                        3.dp
                    } else {
                        (BarAreaHeight * (steps.toFloat() / maxSteps.toFloat())).coerceAtLeast(4.dp)
                    }
                    val barColor = when {
                        isCurrent -> colors.primary
                        isFuture || !isObserved -> colors.outlineVariant.copy(alpha = 0.55f)
                        isSelected -> colors.tertiary
                        else -> colors.primary
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                contentDescription = accessibility
                                selected = isSelected
                            }
                            .clickable(
                                enabled = !isFuture,
                                role = Role.Button,
                                onClick = { selectedSlot = index }
                            ),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(BarAreaHeight)
                                    .background(
                                        colors.primary.copy(alpha = 0.08f),
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                        if (isFuture) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(BarAreaHeight * 0.9f)
                                    .background(
                                        colors.outlineVariant.copy(alpha = 0.12f),
                                        RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                                    )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(barHeight)
                                .background(barColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        )
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            repeat(SLOT_COUNT) { index ->
                Text(
                    text = if (index % 3 == 0) shortTime(index * 2, locale, is24Hour) else "",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun slotRange(index: Int, locale: Locale, is24Hour: Boolean): Pair<String, String> {
    val startHour = index * 2
    return formatTime(startHour, locale, is24Hour) to formatTime((startHour + 2) % 24, locale, is24Hour)
}

private fun formatTime(hour: Int, locale: Locale, is24Hour: Boolean): String =
    LocalTime.of(hour, 0).format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h a", locale))

private fun shortTime(hour: Int, locale: Locale, is24Hour: Boolean): String =
    LocalTime.of(hour, 0)
        .format(DateTimeFormatter.ofPattern(if (is24Hour) "HH" else "ha", locale))
        .lowercase(locale)
