package com.stride.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import kotlin.math.min

private const val MAX_STRETCH = 0.05f

// Streak flame drawn from curves so it can flicker in the accent color
// It is pale while today is open and lights up once the goal is reached
@Composable
fun StreakFlame(lit: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val litOuter = colors.primary
    val litInner = lerp(colors.primary, Color.White, 0.62f)
    val coldOuter = colors.outlineVariant
    val coldInner = colors.surfaceContainerLow

    val heat = animateFloatAsState(
        targetValue = if (lit) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "flameHeat"
    )

    // One bounce when the flame lights up while it is on screen
    val pop = remember { Animatable(1f) }
    var wasLit by remember { mutableStateOf(lit) }
    LaunchedEffect(lit) {
        if (lit && !wasLit) {
            pop.snapTo(0.7f)
            pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 320f))
        }
        wasLit = lit
    }

    // The flicker exists only while lit so a pale flame costs no frames
    val sway: State<Float>
    val grow: State<Float>
    if (lit) {
        val flicker = rememberInfiniteTransition(label = "flameFlicker")
        sway = flicker.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flameSway"
        )
        grow = flicker.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(820, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flameGrow"
        )
    } else {
        sway = remember { mutableFloatStateOf(0f) }
        grow = remember { mutableFloatStateOf(0f) }
    }

    val outer = remember { Path() }
    val inner = remember { Path() }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
            transformOrigin = TransformOrigin(0.5f, 1f)
        }
    ) {
        // Animated values are read here so only drawing repeats on every frame
        val warmth = heat.value
        val lean = sway.value * warmth
        val rise = grow.value * warmth
        val unit = min(size.width, size.height / (1f + MAX_STRETCH))
        outer.flameOuter(lean)
        inner.flameInner(lean, rise)

        // Curves use a one by one box that is stretched upward from the bottom edge
        withTransform({
            translate(left = (size.width - unit) / 2f, top = size.height)
            scale(scaleX = unit, scaleY = unit * (1f + MAX_STRETCH * rise), pivot = Offset.Zero)
            translate(left = 0f, top = -1f)
        }) {
            drawPath(path = outer, color = lerp(coldOuter, litOuter, warmth))
            drawPath(path = inner, color = lerp(coldInner, litInner, warmth))
        }
    }
}

private fun Path.flameOuter(lean: Float) {
    val tipX = 0.52f + 0.07f * lean
    val lickX = 0.24f + 0.03f * lean
    rewind()
    moveTo(tipX, 0f)
    cubicTo(0.56f + 0.04f * lean, 0.16f, 0.90f, 0.36f, 0.90f, 0.64f)
    cubicTo(0.90f, 0.84f, 0.72f, 1.00f, 0.50f, 1.00f)
    cubicTo(0.28f, 1.00f, 0.10f, 0.84f, 0.10f, 0.64f)
    cubicTo(0.10f, 0.50f, 0.16f, 0.40f, lickX, 0.30f)
    cubicTo(0.26f, 0.38f, 0.30f, 0.42f, 0.36f, 0.42f)
    cubicTo(0.36f, 0.26f, 0.42f + 0.04f * lean, 0.12f, tipX, 0f)
    close()
}

private fun Path.flameInner(lean: Float, rise: Float) {
    val top = 0.50f - 0.06f * rise
    val tipX = 0.50f + 0.04f * lean
    rewind()
    moveTo(tipX, top)
    cubicTo(0.56f, top + 0.10f, 0.70f, 0.66f, 0.70f, 0.78f)
    cubicTo(0.70f, 0.89f, 0.61f, 0.95f, 0.50f, 0.95f)
    cubicTo(0.39f, 0.95f, 0.30f, 0.89f, 0.30f, 0.78f)
    cubicTo(0.30f, 0.66f, 0.44f, top + 0.10f, tipX, top)
    close()
}
