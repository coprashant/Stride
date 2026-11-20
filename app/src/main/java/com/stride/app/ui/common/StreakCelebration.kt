package com.stride.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stride.app.R
import com.stride.app.domain.model.StreakInfo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPARK_COUNT = 28
private const val IGNITE_DELAY_MILLIS = 550L

// Shown once per day when the goal is reached and the streak grows
// The flame lights up while the count rolls to the new value and sparks fly out
@Composable
fun StreakCelebrationDialog(streak: StreakInfo, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var ignited by remember { mutableStateOf(false) }
    val entrance = remember { Animatable(0.5f) }
    val burst = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { entrance.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
        delay(IGNITE_DELAY_MILLIS)
        ignited = true
        burst.animateTo(1f, tween(durationMillis = 1100, easing = LinearEasing))
    }

    // Today stays open in the strip until the flame lights up
    val week = remember(streak.week, ignited) {
        streak.week.mapIndexed { index, day ->
            if (index == streak.week.lastIndex) day.copy(met = ignited) else day
        }
    }
    val isBest = streak.current > 1 && streak.current >= streak.best

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SparkBurst(progress = { burst.value }, modifier = Modifier.matchParentSize())
                    StreakFlame(
                        lit = ignited,
                        modifier = Modifier
                            .size(128.dp)
                            .graphicsLayer {
                                scaleX = entrance.value
                                scaleY = entrance.value
                            }
                    )
                }
                RollingNumber(
                    value = if (ignited) streak.current else (streak.current - 1).coerceAtLeast(0),
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.primary
                )
                Text(
                    text = stringResource(R.string.streak_celebrate_title),
                    style = MaterialTheme.typography.titleLarge
                )
                StreakWeekStrip(week = week, modifier = Modifier.padding(vertical = 4.dp))
                if (isBest) {
                    Text(
                        text = stringResource(R.string.streak_celebrate_best),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.tertiary,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = stringResource(
                        if (streak.current <= 1) R.string.streak_celebrate_first else R.string.streak_celebrate_body
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(R.string.action_continue))
                }
            }
        }
    }
}

private class Spark(
    val angle: Float,
    val reach: Float,
    val radius: Float,
    val tone: Int,
    val delay: Float,
    val round: Boolean
)

// Dots and strips in the accent colors that fly out from behind the flame and fade
@Composable
private fun SparkBurst(progress: () -> Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val tones = remember(colors.primary, colors.tertiary) {
        listOf(
            colors.primary,
            colors.tertiary,
            lerp(colors.primary, Color.White, 0.45f),
            lerp(colors.tertiary, Color.White, 0.35f)
        )
    }
    val sparks = remember {
        val random = Random(11)
        List(SPARK_COUNT) { index ->
            Spark(
                angle = (index + random.nextFloat()) / SPARK_COUNT * 2f * PI.toFloat(),
                reach = 0.55f + random.nextFloat() * 0.45f,
                radius = 2.5f + random.nextFloat() * 3.5f,
                tone = index % 4,
                delay = random.nextFloat() * 0.2f,
                round = index % 3 != 0
            )
        }
    }

    Canvas(modifier = modifier) {
        val time = progress()
        if (time <= 0f || time >= 1f) return@Canvas
        val center = Offset(size.width / 2f, size.height * 0.56f)
        val maxReach = size.width * 0.48f

        val glowRadius = maxReach * (0.45f + 0.55f * time)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tones[0].copy(alpha = 0.32f * (1f - time)), Color.Transparent),
                center = center,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = center
        )

        for (spark in sparks) {
            val local = ((time - spark.delay) / (1f - spark.delay)).coerceIn(0f, 1f)
            if (local <= 0f) continue
            val eased = 1f - (1f - local) * (1f - local) * (1f - local)
            val distance = maxReach * spark.reach * eased
            val x = center.x + cos(spark.angle) * distance
            val y = center.y + sin(spark.angle) * distance * 0.8f + size.height * 0.16f * local * local
            val radius = spark.radius.dp.toPx() * (1f - 0.35f * local)
            val color = tones[spark.tone].copy(alpha = 1f - local * local)
            if (spark.round) {
                drawCircle(color = color, radius = radius, center = Offset(x, y))
            } else {
                rotate(degrees = 220f * local + spark.angle * 57.3f, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x - radius * 1.4f, y - radius * 0.55f),
                        size = Size(radius * 2.8f, radius * 1.1f),
                        cornerRadius = CornerRadius(radius * 0.5f)
                    )
                }
            }
        }
    }
}
