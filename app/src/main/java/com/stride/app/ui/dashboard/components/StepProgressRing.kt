package com.stride.app.ui.dashboard.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.ui.format.Formatters
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun StepProgressRing(steps: Int, goal: Int, modifier: Modifier = Modifier) {
    val safeGoal = goal.coerceAtLeast(1)
    val targetProgress = (steps.toFloat() / safeGoal).coerceIn(0f, 1f)
    val reached = steps >= safeGoal

    // Animates from zero on initial mount then tracks live updates smoothly
    val animatedProgress = remember { Animatable(0f) }
    val animatedSteps = remember { Animatable(0f) }
    val celebrationRipple = remember { Animatable(0f) }
    var hasMounted by remember { mutableStateOf(false) }
    var wasReached by remember { mutableStateOf(false) }

    LaunchedEffect(targetProgress, steps) {
        val duration = if (!hasMounted) 1100 else 450
        val easing = if (!hasMounted) EaseOutCubic else FastOutSlowInEasing
        hasMounted = true

        launch {
            animatedProgress.animateTo(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = duration, easing = easing)
            )
        }
        launch {
            animatedSteps.animateTo(
                targetValue = steps.toFloat(),
                animationSpec = tween(durationMillis = duration, easing = easing)
            )
        }
    }

    LaunchedEffect(reached) {
        if (reached && !wasReached) {
            celebrationRipple.snapTo(0f)
            celebrationRipple.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = EaseOutCubic)
            )
        }
        wasReached = reached
    }

    // Gentle breathing halo active only after daily goal is reached
    val breathingAlpha: State<Float> = if (reached) {
        rememberInfiniteTransition(label = "goalPulse").animateFloat(
            initialValue = 0.06f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "goalGlow"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val progress = animatedProgress.value
    val shownSteps = animatedSteps.value.roundToInt()
    val percent = ((steps.toFloat() / safeGoal) * 100f).roundToInt()

    val goalText = Formatters.groupedNumber(safeGoal.toLong())
    val description = stringResource(
        R.string.ring_description,
        Formatters.groupedNumber(steps.toLong()),
        goalText
    )

    val colors = MaterialTheme.colorScheme
    val trackColor = colors.outlineVariant
    val startColor = colors.primary
    val middleColor = colors.secondary
    val endColor = colors.tertiary

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 20.dp.toPx()
            val inset = 22.dp.toPx()
            val arcDiameter = (size.width - inset * 2f).coerceAtLeast(0f)
            val arcSize = Size(arcDiameter, arcDiameter)
            val topLeft = Offset(inset, inset)
            val radius = arcDiameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Expanding one-shot celebration ripple when crossing goal
            val ripple = celebrationRipple.value
            if (ripple > 0f && ripple < 1f) {
                val rippleRadius = radius + (18.dp.toPx() * ripple)
                drawCircle(
                    color = endColor.copy(alpha = (1f - ripple) * 0.35f),
                    radius = rippleRadius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx() * (1f - ripple * 0.5f))
                )
            }

            // Soft breathing aura once goal is completed
            val glowAlpha = breathingAlpha.value
            if (glowAlpha > 0f) {
                drawArc(
                    color = endColor.copy(alpha = glowAlpha),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset - 5.dp.toPx(), inset - 5.dp.toPx()),
                    size = Size(arcSize.width + 10.dp.toPx(), arcSize.height + 10.dp.toPx()),
                    style = Stroke(width = strokeWidth + 8.dp.toPx())
                )
            }

            // Base circular track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            for (index in 0 until 60) {
                val majorTick = index % 5 == 0
                val angle = Math.toRadians(index * 6.0 - 90.0)
                val innerRadius = radius + 12.dp.toPx()
                val outerRadius = radius + (if (majorTick) 18.dp else 15.dp).toPx()
                val tickColor = when {
                    index == 0 -> endColor
                    majorTick -> startColor
                    else -> trackColor
                }
                drawLine(
                    color = tickColor,
                    start = Offset(
                        center.x + (innerRadius * cos(angle)).toFloat(),
                        center.y + (innerRadius * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerRadius * cos(angle)).toFloat(),
                        center.y + (outerRadius * sin(angle)).toFloat()
                    ),
                    strokeWidth = (if (majorTick) 1.5.dp else 1.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }

            if (progress > 0f) {
                val sweepAngle = 360f * progress
                val headColor = lerp(startColor, endColor, progress.coerceIn(0f, 1f))

                // Seamless sweep gradient avoids color seam at 12 o clock cap
                rotate(degrees = -90f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.0f to startColor,
                                0.52f to middleColor,
                                0.82f to endColor,
                                1.0f to startColor
                            )
                        ),
                        startAngle = 0f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Luminous head marker tracking the leading tip of the arc
                val tipAngleRad = Math.toRadians((sweepAngle - 90f).toDouble())
                val tipCenter = Offset(
                    x = center.x + (radius * cos(tipAngleRad)).toFloat(),
                    y = center.y + (radius * sin(tipAngleRad)).toFloat()
                )
                val tipScale = (progress / 0.08f).coerceIn(0f, 1f)
                if (tipScale > 0f) {
                    drawCircle(
                        color = headColor.copy(alpha = 0.28f * tipScale),
                        radius = 15.dp.toPx() * tipScale,
                        center = tipCenter
                    )
                    drawCircle(
                        color = if (headColor.luminance() > 0.179f) {
                            Color.Black.copy(alpha = tipScale)
                        } else {
                            Color.White.copy(alpha = tipScale)
                        },
                        radius = 3.5.dp.toPx() * tipScale,
                        center = tipCenter
                    )
                }
            }

            val centerRadius = (radius - strokeWidth / 2f - 6.dp.toPx()).coerceAtLeast(0f)
            drawCircle(
                color = colors.surfaceContainerLow,
                radius = centerRadius,
                center = center
            )
            drawCircle(
                color = trackColor,
                radius = centerRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = Formatters.groupedNumber(shownSteps.toLong()),
                style = MaterialTheme.typography.displayMedium,
                color = colors.onSurface
            )
            Text(
                text = stringResource(R.string.ring_goal, goalText),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Text(
                text = Formatters.number(percent) + "%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (reached) colors.tertiary else colors.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}