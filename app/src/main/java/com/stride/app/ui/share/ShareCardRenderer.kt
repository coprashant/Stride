package com.stride.app.ui.share

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.stride.app.R
import com.stride.app.core.math.RouteGap
import com.stride.app.domain.model.RoutePoint
import com.stride.app.ui.theme.Palette
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal class ThemeColors(
    val top: Int,
    val bottom: Int,
    val text: Int,
    val sub: Int,
    val line: Int,
    val dots: Int,
    val chip: Int,
    val dark: Boolean
)

internal fun themeColors(theme: CardTheme): ThemeColors = when (theme) {
    CardTheme.NIGHT -> ThemeColors(
        0xFF08141A.toInt(), 0xFF14403A.toInt(), Color.WHITE, 0xFFA9C4BE.toInt(),
        0xFF5CE1C4.toInt(), 0x18FFFFFF, 0x24FFFFFF, true
    )
    CardTheme.AURORA -> ThemeColors(
        0xFF0B1026.toInt(), 0xFF3B2A8C.toInt(), Color.WHITE, 0xFFC9CBF2.toInt(),
        0xFF67E8F9.toInt(), 0x18FFFFFF, 0x24FFFFFF, true
    )
    CardTheme.SUNSET -> ThemeColors(
        0xFFFF8A4C.toInt(), 0xFFB52A6B.toInt(), Color.WHITE, 0xFFFFE6D6.toInt(),
        Color.WHITE, 0x22FFFFFF, 0x30FFFFFF, true
    )
    CardTheme.PAPER -> ThemeColors(
        0xFFF9FCFB.toInt(), 0xFFD9EAE4.toInt(), 0xFF111413.toInt(), 0xFF4B5C58.toInt(),
        0xFF16806C.toInt(), 0x14000000, 0x14000000, false
    )
    CardTheme.MONO -> ThemeColors(
        Color.BLACK, 0xFF1A1A1A.toInt(), Color.WHITE, 0xFF9C9C9C.toInt(),
        Color.WHITE, 0x18FFFFFF, 0x24FFFFFF, true
    )
    CardTheme.CLEAR -> ThemeColors(
        Color.TRANSPARENT, Color.TRANSPARENT, Color.WHITE, 0xFFEDEDED.toInt(),
        Color.WHITE, Color.TRANSPARENT, 0x40000000, true
    )
}

object ShareCardRenderer {

    // The longest side of the final image
    fun fullSide(format: CardFormat): Int = max(format.width, format.height)

    // Draws the card in design pixels then scales it so a preview and the final file match
    fun render(
        context: Context,
        data: CardData,
        options: CardOptions,
        maxSide: Int,
        checker: Boolean = false,
        photo: Bitmap? = null
    ): Bitmap {
        val format = options.format
        val scale = maxSide.toFloat() / fullSide(format)
        val width = (format.width * scale).roundToInt().coerceAtLeast(1)
        val height = (format.height * scale).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        CardPainter(context, data, options, canvas, checker, photo).draw()
        return bitmap
    }
}

private class CardPainter(
    private val context: Context,
    private val data: CardData,
    private val options: CardOptions,
    private val canvas: Canvas,
    private val checker: Boolean,
    private val photo: Bitmap?
) {
    private val format = options.format
    private val w = format.width.toFloat()
    private val h = format.height.toFloat()
    private val wide = format.width > format.height
    private val pad = 72f
    // A picture only counts once it has loaded, until then the theme colors are drawn
    private val photoMode = options.background == BackgroundMode.PHOTO && photo != null
    private val clear = !photoMode && options.theme == CardTheme.CLEAR

    // Pictures and the transparent card both need light text with a soft shadow
    private val overlay = clear || photoMode
    private val colors = themeColors(if (photoMode) CardTheme.CLEAR else options.theme)
    private val bt = if (format == CardFormat.SQUARE) 0.78f else 1f
    private val fontScale = options.fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    private val textScale = fontScale * bt
    private val typeface: Typeface? = when (options.fontFamily) {
        CardFontFamily.STRIDE -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        CardFontFamily.SANS -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        CardFontFamily.SERIF -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        CardFontFamily.MONOSPACE -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }

    private val lineColor: Int = options.lineAccent?.let { accent ->
        val base = Palette.swatch(accent).toArgb()
        if (colors.dark && !clear) ColorUtils.blendARGB(base, Color.WHITE, 0.25f) else base
    } ?: colors.line

    fun draw() {
        drawBackground()

        val textLeft: Float
        val textRight: Float
        val brandTop: Float
        val blockTop: Float
        val routeRect: RectF
        val blockHeight = block(0f, 0f, 0f, false)
        if (wide) {
            textLeft = w * 0.55f
            textRight = w - pad
            brandTop = pad
            val contentTop = brandTop + BRAND_HEIGHT + 40f
            val contentBottom = h - pad
            blockTop = positionBlockTop(contentTop, contentBottom, blockHeight)
            routeRect = RectF(pad, pad, w * 0.5f, h - pad)
        } else {
            brandTop = format.safeTop.toFloat()
            textLeft = pad
            textRight = w - pad
            val contentTop = brandTop + BRAND_HEIGHT + 40f
            val contentBottom = h - format.safeBottom
            blockTop = positionBlockTop(contentTop, contentBottom, blockHeight)
            val routeTop: Float
            val routeBottom: Float
            if (options.contentPosition == CardContentPosition.TOP) {
                routeTop = (blockTop + blockHeight + 40f).coerceAtMost(contentBottom)
                routeBottom = contentBottom
            } else {
                routeTop = contentTop
                routeBottom = (blockTop - 40f).coerceAtLeast(contentTop)
            }
            routeRect = RectF(pad, routeTop, w - pad, routeBottom)
        }

        drawBrand(textLeft, brandTop, textRight)
        if (options.showRoute) drawRoute(routeRect)
        block(textLeft, textRight, blockTop, true)
    }

    private fun positionBlockTop(top: Float, bottom: Float, blockHeight: Float): Float {
        val remaining = (bottom - top - blockHeight).coerceAtLeast(0f)
        return top + when (options.contentPosition) {
            CardContentPosition.TOP -> 0f
            CardContentPosition.CENTER -> remaining / 2f
            CardContentPosition.BOTTOM -> remaining
        }
    }

    private fun drawBackground() {
        if (photoMode && photo != null) {
            drawPhoto(photo)
            return
        }
        if (clear) {
            if (checker) drawChecker()
            return
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 0f, h, colors.top, colors.bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)

        if (options.showPattern) {
            val dot = Paint(Paint.ANTI_ALIAS_FLAG)
            dot.color = colors.dots
            var y = 36f
            while (y < h) {
                var x = 36f
                while (x < w) {
                    canvas.drawCircle(x, y, 2.4f, dot)
                    x += 60f
                }
                y += 60f
            }
        }
    }

    // Fills the card with the picture, cropping the edges that do not fit
    private fun drawPhoto(bitmap: Bitmap) {
        val scale = max(w / bitmap.width, h / bitmap.height)
        val drawnW = bitmap.width * scale
        val drawnH = bitmap.height * scale
        val left = (w - drawnW) / 2f
        val top = (h - drawnH) / 2f
        val picture = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawnW, top + drawnH), picture)

        // An even darkening chosen by the person
        val dim = options.photoDim.alpha
        if (dim > 0f) {
            val veil = Paint().apply { color = Color.argb((dim * 255f).roundToInt(), 0, 0, 0) }
            canvas.drawRect(0f, 0f, w, h, veil)
        }

        // A gentle fade behind the top row and the stats so text stays readable on bright photos
        val fade = Paint()
        fade.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x66000000, 0x00000000, 0x00000000, 0x99000000.toInt()),
            floatArrayOf(0f, 0.22f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fade)
    }

    // Only the preview shows this so transparency is visible
    private fun drawChecker() {
        val a = Paint().apply { color = 0xFF4A4A4A.toInt() }
        val b = Paint().apply { color = 0xFF5A5A5A.toInt() }
        val size = 40f
        var row = 0
        var y = 0f
        while (y < h) {
            var col = 0
            var x = 0f
            while (x < w) {
                canvas.drawRect(x, y, x + size, y + size, if ((row + col) % 2 == 0) a else b)
                x += size
                col++
            }
            y += size
            row++
        }
    }

    private fun textPaint(color: Int, size: Float, weight: Int, spacing: Float = 0f): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = color
        paint.textSize = size * fontScale
        paint.letterSpacing = spacing
        if (typeface != null) {
            paint.typeface = typeface
            val applied = paint.setFontVariationSettings("'wght' $weight")
            if (!applied && weight >= 600) paint.isFakeBoldText = true
        } else if (weight >= 600) {
            paint.isFakeBoldText = true
        }
        if (overlay) paint.setShadowLayer(8f, 0f, 2f, 0x99000000.toInt())
        return paint
    }

    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f) return ""
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "\u2026"
        val count = paint.breakText(text, true, maxWidth - paint.measureText(ellipsis), null)
        return text.take(count).trimEnd() + ellipsis
    }

    private fun alignedTextX(left: Float, width: Float): Float = when (options.textAlignment) {
        CardTextAlignment.LEFT -> left
        CardTextAlignment.CENTER -> left + width / 2f
        CardTextAlignment.RIGHT -> left + width
    }

    private fun textAlign(): Paint.Align = when (options.textAlignment) {
        CardTextAlignment.LEFT -> Paint.Align.LEFT
        CardTextAlignment.CENTER -> Paint.Align.CENTER
        CardTextAlignment.RIGHT -> Paint.Align.RIGHT
    }

    // The name sits on the left and the activity type chip on the right
    private fun drawBrand(left: Float, top: Float, right: Float) {
        val name = textPaint(colors.text, 52f, 800)
        val baseline = top + BRAND_HEIGHT / 2f - (name.ascent() + name.descent()) / 2f
        val chipText = textPaint(colors.text, 28f, 700, 0.08f)
        val label = data.typeLabel.uppercase(Locale.getDefault())
        val maxLabel = (right - left) * 0.35f
        val shown = fit(label, chipText, maxLabel)
        val textWidth = chipText.measureText(shown)
        val chipRect = RectF(right - textWidth - 44f, top + 14f, right, top + BRAND_HEIGHT - 14f)

        // Keep the name from running under the chip on narrow layouts
        val nameRoom = chipRect.left - left - 24f
        canvas.drawText(fit(data.brand, name, nameRoom), left, baseline, name)

        val chipFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.chip }
        canvas.drawRoundRect(chipRect, chipRect.height() / 2f, chipRect.height() / 2f, chipFill)
        val chipBase = chipRect.centerY() - (chipText.ascent() + chipText.descent()) / 2f
        canvas.drawText(shown, chipRect.left + 22f, chipBase, chipText)
    }

    // Walks the text block from the top and returns its height so layout and drawing agree
    private fun block(left: Float, right: Float, startY: Float, draw: Boolean): Float {
        val width = right - left
        var y = startY

        if (options.showTitle) {
            if (draw) {
                val paint = textPaint(colors.text, 56f * bt, 800)
                paint.textAlign = textAlign()
                canvas.drawText(
                    fit(data.title, paint, width),
                    alignedTextX(left, width),
                    y + 50f * textScale,
                    paint
                )
            }
            y += 70f * textScale
        }
        if (options.showDate) {
            if (draw) {
                val paint = textPaint(colors.sub, 34f * bt, 500)
                paint.textAlign = textAlign()
                canvas.drawText(
                    fit(data.dateText, paint, width),
                    alignedTextX(left, width),
                    y + 30f * textScale,
                    paint
                )
            }
            y += 48f * textScale
        }
        if ((options.showTitle || options.showDate) && (options.showDistance || visibleStats().isNotEmpty())) {
            y += 24f * textScale
        }

        if (options.showDistance && draw) {
            val number = textPaint(colors.text, 190f * bt, 800)
            val unit = textPaint(colors.sub, 56f * bt, 600)
            val value = fit(data.distance.value, number, width * 0.75f)
            val valueWidth = number.measureText(value)
            val gap = if (data.distance.unit.isEmpty()) 0f else 18f * textScale
            val unitText = fit(data.distance.unit, unit, (width - valueWidth - gap).coerceAtLeast(0f))
            val unitWidth = unit.measureText(unitText)
            val contentWidth = valueWidth + gap + unitWidth
            val start = when (options.textAlignment) {
                CardTextAlignment.LEFT -> left
                CardTextAlignment.CENTER -> left + (width - contentWidth) / 2f
                CardTextAlignment.RIGHT -> right - contentWidth
            }
            canvas.drawText(value, start, y + 140f * textScale, number)
            if (unitText.isNotEmpty()) {
                canvas.drawText(unitText, start + valueWidth + gap, y + 140f * textScale, unit)
            }
        }
        if (options.showDistance) y += 190f * textScale + 24f * textScale

        val stats = visibleStats()
        if (stats.isNotEmpty()) {
            val columns = stats.size
            val colWidth = width / columns
            val valueSize = (if (columns > 2) 46f else 66f) * bt
            val labelSize = 26f * bt
            if (draw) {
                stats.forEachIndexed { index, stat ->
                    drawStat(stat, left + colWidth * index, y, colWidth - 16f, labelSize, valueSize)
                }
            }
            y += labelSize * fontScale + 18f * textScale + valueSize * fontScale + 12f * textScale
        }

        return y - startY
    }

    private fun visibleStats(): List<CardStat> = buildList {
        if (options.showMovingTime) add(data.movingTime)
        if (options.showPace) add(data.pace)
        if (options.showElevation) add(data.elevation)
        if (options.showCalories) add(data.calories)
    }

    private fun drawStat(stat: CardStat, x: Float, y: Float, maxWidth: Float, labelSize: Float, valueSize: Float) {
        val value = textPaint(colors.text, valueSize, 800)
        val unit = textPaint(colors.sub, valueSize * 0.5f, 600)
        val fitsBeside = stat.unit.isNotEmpty() &&
            value.measureText(stat.value) + 10f + unit.measureText(stat.unit) <= maxWidth
        val labelText = if (stat.unit.isNotEmpty() && !fitsBeside) stat.label + " " + stat.unit else stat.label

        val label = textPaint(colors.sub, labelSize, 600, 0.06f)
        label.textAlign = textAlign()
        canvas.drawText(
            fit(labelText.uppercase(Locale.getDefault()), label, maxWidth),
            alignedTextX(x, maxWidth),
            y + labelSize * fontScale,
            label
        )

        val baseline = y + labelSize * fontScale + 18f * textScale + valueSize * fontScale * 0.85f
        val shownValue = fit(stat.value, value, if (fitsBeside) maxWidth - unit.measureText(stat.unit) - 10f else maxWidth)
        val shownValueWidth = value.measureText(shownValue)
        if (fitsBeside) {
            val groupWidth = shownValueWidth + 10f + unit.measureText(stat.unit)
            val groupLeft = when (options.textAlignment) {
                CardTextAlignment.LEFT -> x
                CardTextAlignment.CENTER -> x + (maxWidth - groupWidth) / 2f
                CardTextAlignment.RIGHT -> x + maxWidth - groupWidth
            }
            canvas.drawText(shownValue, groupLeft, baseline, value)
            canvas.drawText(stat.unit, groupLeft + shownValueWidth + 10f, baseline, unit)
        } else {
            value.textAlign = textAlign()
            canvas.drawText(shownValue, alignedTextX(x, maxWidth), baseline, value)
        }
    }

    private fun drawRoute(rect: RectF) {
        val all = data.points
        if (all.size < 2 || rect.width() < 40f || rect.height() < 40f) {
            val paint = textPaint(colors.sub, 34f, 500)
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(fit(data.noRouteText, paint, rect.width()), rect.centerX(), rect.centerY(), paint)
            return
        }

        // Thin out very long routes so drawing stays quick
        val points = if (all.size > MAX_DRAW_POINTS) {
            val step = (all.size + MAX_DRAW_POINTS - 1) / MAX_DRAW_POINTS
            all.filterIndexed { index, _ -> index % step == 0 || index == all.lastIndex }
        } else {
            all
        }

        var minLat = Double.MAX_VALUE
        var maxLat = -Double.MAX_VALUE
        var minLon = Double.MAX_VALUE
        var maxLon = -Double.MAX_VALUE
        points.forEach {
            minLat = min(minLat, it.latitude)
            maxLat = max(maxLat, it.latitude)
            minLon = min(minLon, it.longitude)
            maxLon = max(maxLon, it.longitude)
        }
        val midLat = Math.toRadians((minLat + maxLat) / 2.0)
        val lonScale = cos(midLat)
        val spanX = ((maxLon - minLon) * lonScale).coerceAtLeast(1e-9)
        val spanY = (maxLat - minLat).coerceAtLeast(1e-9)

        val stroke = BASE_STROKE * options.lineWidth.factor
        val inset = stroke * 2f + MARKER_RADIUS + 8f
        val availW = (rect.width() - inset * 2f).toDouble()
        val availH = (rect.height() - inset * 2f).toDouble()
        val scale = min(availW / spanX, availH / spanY)
        val offX = rect.left + (rect.width() - (spanX * scale).toFloat()) / 2f
        val offY = rect.top + (rect.height() - (spanY * scale).toFloat()) / 2f

        fun px(p: RoutePoint): Float = (offX + (p.longitude - minLon) * lonScale * scale).toFloat()
        fun py(p: RoutePoint): Float = (offY + (maxLat - p.latitude) * scale).toFloat()

        // A long gap in time breaks the line instead of drawing a straight jump
        val path = Path()
        var open = false
        var previous: RoutePoint? = null
        points.forEach { point ->
            val last = previous
            val gap = last != null && RouteGap.isBreak(last, point)
            if (!open || gap) {
                path.moveTo(px(point), py(point))
                open = true
            } else {
                path.lineTo(px(point), py(point))
            }
            previous = point
        }

        if (!overlay) {
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            glow.style = Paint.Style.STROKE
            glow.strokeCap = Paint.Cap.ROUND
            glow.strokeJoin = Paint.Join.ROUND
            glow.strokeWidth = stroke * 2.4f
            glow.color = ColorUtils.setAlphaComponent(lineColor, if (colors.dark) 90 else 50)
            glow.maskFilter = BlurMaskFilter(stroke * 1.2f, BlurMaskFilter.Blur.NORMAL)
            canvas.drawPath(path, glow)
        }

        val line = Paint(Paint.ANTI_ALIAS_FLAG)
        line.style = Paint.Style.STROKE
        line.strokeCap = Paint.Cap.ROUND
        line.strokeJoin = Paint.Join.ROUND
        line.strokeWidth = stroke
        line.color = lineColor
        if (overlay) line.setShadowLayer(10f, 0f, 3f, 0x99000000.toInt())
        canvas.drawPath(path, line)

        if (options.showMarkers) {
            drawMarker(px(points.first()), py(points.first()), 0xFF2EA043.toInt())
            drawMarker(px(points.last()), py(points.last()), 0xFFD73A49.toInt())
        }
    }

    private fun drawMarker(x: Float, y: Float, color: Int) {
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawCircle(x, y, MARKER_RADIUS + 5f, ring)
        canvas.drawCircle(x, y, MARKER_RADIUS, fill)
    }

    private companion object {
        const val MIN_FONT_SCALE = 0.7f
        const val MAX_FONT_SCALE = 1.3f
        const val BRAND_HEIGHT = 84f
        const val BASE_STROKE = 16f
        const val MARKER_RADIUS = 14f
        const val MAX_DRAW_POINTS = 3000
    }
}
