package com.stride.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// shared stroke width
private const val STROKE = 1.75f

// build a 24 by 24 icon
private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

// stroke only path
private fun ImageVector.Builder.outline(
    width: Float = STROKE,
    block: PathBuilder.() -> Unit
) = path(
    fill = null,
    stroke = SolidColor(Color.Black),
    strokeLineWidth = width,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = block
)

// fill only path with holes
private fun ImageVector.Builder.solid(block: PathBuilder.() -> Unit) = path(
    fill = SolidColor(Color.Black),
    pathFillType = PathFillType.EvenOdd,
    pathBuilder = block
)

// full circle
private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, true, true, 2 * r, 0f)
    arcToRelative(r, r, 0f, true, true, -2 * r, 0f)
    close()
}

// stopwatch side parts
private fun ImageVector.Builder.stopwatchParts() {
    outline { // crown and stem
        moveTo(9.5f, 2.5f); lineTo(14.5f, 2.5f)
        moveTo(12f, 2.5f); lineTo(12f, 6f)
    }
    outline { // side button
        moveTo(18f, 7.2f); lineTo(19.3f, 5.9f)
    }
}

internal object NavIcons {

    val Today: ImageVector = Icons.Outlined.Home
    val TodaySelected: ImageVector = Icons.Filled.Home

    // record stopwatch outlined
    val Record: ImageVector = icon("NavRecord") {
        outline { circle(12f, 13.5f, 7.5f) }
        outline { // hand
            moveTo(12f, 9.5f); lineTo(12f, 13.5f); lineTo(14.5f, 15f)
        }
        stopwatchParts()
    }

    // record stopwatch filled
    val RecordSelected: ImageVector = icon("NavRecordSelected") {
        solid {
            circle(12f, 13.5f, 7.5f)
            // hand cutout
            moveTo(11.1f, 9.5f)
            lineTo(12.9f, 9.5f)
            lineTo(12.9f, 12.6f)
            lineTo(15.1f, 13.9f)
            lineTo(14.2f, 15.4f)
            lineTo(11.1f, 13.6f)
            close()
        }
        stopwatchParts()
    }

    val Activities: ImageVector = Icons.AutoMirrored.Outlined.List
    val ActivitiesSelected: ImageVector = Icons.AutoMirrored.Filled.List
    val Progress: ImageVector = Icons.Outlined.BarChart
    val ProgressSelected: ImageVector = Icons.Filled.BarChart
}