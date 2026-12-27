package io.github.robertflorin15.altius.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.stats.CHART_MIN_SCALE
import io.github.robertflorin15.altius.stats.DayLevel
import io.github.robertflorin15.altius.stats.color
import io.github.robertflorin15.altius.stats.dotCount
import io.github.robertflorin15.altius.stats.heatmap
import kotlin.math.min

enum class WidgetKind { HEATMAP, USED_TODAY, CLOSED }

private const val PADDING = 16f
private val DimDot = Color(0xFF333331)

/**
 * Draws a widget as one picture, so it can use Inter and the app's dots.
 * All sizes are in dp.
 */
class WidgetPainter(private val context: Context, private val width: Float, private val height: Float) {
    private val density = context.resources.displayMetrics.density
    private val bitmap: Bitmap =
        createBitmap((width * density).toInt().coerceAtLeast(1), (height * density).toInt().coerceAtLeast(1))
    // Canvas has its own "density", so ours is passed in first.
    private val canvas = Canvas(bitmap).also { it.scale(density, density) }
    private val inter = context.resources.getFont(R.font.inter_variable)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)

    fun paint(kind: WidgetKind, data: WidgetData): Bitmap {
        when (kind) {
            WidgetKind.HEATMAP -> heatmapWidget(data)
            WidgetKind.USED_TODAY -> usedWidget(data)
            WidgetKind.CLOSED -> closedWidget(data)
        }
        return bitmap
    }

    private fun text(size: Float, color: Color, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).also {
        it.typeface = inter
        it.fontVariationSettings = if (bold) "'wght' 600" else "'wght' 400"
        it.textSize = size
        it.color = color.toArgb()
    }

    private fun labelPaint() = text(11f, AltiusColors.Muted).also { it.letterSpacing = 0.12f }

    private fun label(value: Int) = context.getString(value).uppercase()

    private fun heatmapWidget(data: WidgetData) {
        val top = PADDING + 22f
        val gridWidth = width - 2 * PADDING
        val gridHeight = height - PADDING - top
        val weeks = weeksThatFit(gridWidth, gridHeight)

        val paint = labelPaint()
        val left = context.getString(R.string.today_weeks, weeks).uppercase()
        val right = label(if (data.hasLimits) R.string.today_under_limit else R.string.widget_set_limit)
        canvas.drawText(left, PADDING, PADDING + 9f, paint)
        if (paint.measureText(left) + paint.measureText(right) + 8f <= gridWidth) {
            canvas.drawText(right, width - PADDING - paint.measureText(right), PADDING + 9f, paint)
        }

        val column = gridWidth / weeks
        val row = gridHeight / 7
        val radius = min(column, row) * 0.38f
        heatmap(data.days, data.today, weeks).forEachIndexed { day, level ->
            val x = PADDING + column * (day / 7 + 0.5f)
            val y = top + row * (day % 7 + 0.5f)
            if (level == DayLevel.UNKNOWN) {
                dot.style = Paint.Style.STROKE
                dot.strokeWidth = 0.8f
                dot.color = AltiusColors.Outline.toArgb()
            } else {
                dot.style = Paint.Style.FILL
                dot.color = level.color().toArgb()
            }
            canvas.drawCircle(x, y, radius, dot)
        }
    }

    /** A big number with small units, on the baseline [y]. */
    private fun number(y: Float, vararg parts: Pair<String, Boolean>) {
        val big = text(30f, AltiusColors.Ink, bold = true)
        val small = text(14f, AltiusColors.Muted, bold = true)
        var x = PADDING
        parts.forEach { (value, isBig) ->
            val paint = if (isBig) big else small
            canvas.drawText(value, x, y, paint)
            x += paint.measureText(value)
        }
    }

    private fun message(value: Int) {
        val paint = text(12f, AltiusColors.Muted)
        val room = (width - 2 * PADDING).toInt().coerceAtLeast(1)
        val words = context.getString(value)
        val layout = StaticLayout.Builder.obtain(words, 0, words.length, paint, room)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.withTranslation(PADDING, PADDING + 24f) { layout.draw(this) }
    }

    private fun usedWidget(data: WidgetData) {
        canvas.drawText(label(R.string.today_used), PADDING, PADDING + 9f, labelPaint())
        val minutes = data.usedMin
        if (!data.hasRules) return message(R.string.widget_no_rules)
        if (minutes == null) return message(R.string.widget_no_access)

        val hours = context.getString(R.string.unit_hours)
        val unit = context.getString(R.string.unit_minutes)
        val baseline = PADDING + 44f
        if (minutes >= 60) {
            number(baseline, "${minutes / 60}" to true, " $hours " to false, "${minutes % 60}" to true, " $unit" to false)
        } else {
            number(baseline, "$minutes" to true, " $unit" to false)
        }

        val top = baseline + 12f
        val room = height - PADDING - top
        val column = (width - 2 * PADDING) / data.week.size
        val step = min(min(column, 8f), room)
        if (step < 3f) return
        val rows = (room / step).toInt().coerceIn(1, 12)
        val max = data.week.maxOf { it ?: 0 }.coerceAtLeast(CHART_MIN_SCALE)
        dot.style = Paint.Style.FILL
        data.week.forEachIndexed { index, value ->
            val count = dotCount(value ?: 0, max, rows)
            val color = when {
                count == 0 -> AltiusColors.Outline
                index == data.week.lastIndex -> AltiusColors.Ink
                else -> AltiusColors.Muted
            }
            dot.color = color.toArgb()
            val x = PADDING + column * (index + 0.5f)
            repeat(count.coerceAtLeast(1)) { canvas.drawCircle(x, height - PADDING - step * (it + 0.5f), step * 0.36f, dot) }
        }
    }

    private fun closedWidget(data: WidgetData) {
        canvas.drawText(label(R.string.today_closed), PADDING, PADDING + 9f, labelPaint())
        val baseline = PADDING + 44f
        number(baseline, "${data.closed}" to true, " /${data.opens}" to false)

        val top = baseline + 12f
        val step = 18f
        val columns = ((width - 2 * PADDING) / step).toInt()
        val rows = ((height - PADDING - top) / step).toInt()
        val dots = closedDots(data.closed, data.opens, columns * rows)
        dot.style = Paint.Style.FILL
        repeat(dots.total) { index ->
            dot.color = (if (index < dots.filled) AltiusColors.Ink else DimDot).toArgb()
            canvas.drawCircle(
                PADDING + step * (index % columns + 0.5f),
                top + step * (index / columns + 0.5f),
                step * 0.36f,
                dot,
            )
        }
    }
}
