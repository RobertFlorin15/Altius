package io.github.robertflorin15.altius.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.robertflorin15.altius.core.design.AltiusColors

private const val DOTS = 12

/** A full column is at least this long, so a few minutes stay a few dots. */
private const val MIN_SCALE = 60

/** One column of dots per day, today in ink. */
@Composable
fun DotChart(days: List<Int?>, description: String, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .fillMaxWidth()
            .height(120.dp)
            .semantics { contentDescription = description },
    ) {
        val column = size.width / days.size
        val step = size.height / DOTS
        val radius = step * 0.34f
        val max = days.maxOf { it ?: 0 }.coerceAtLeast(MIN_SCALE)
        days.forEachIndexed { index, minutes ->
            val x = column * (index + 0.5f)
            val count = dotCount(minutes ?: 0, max, DOTS)
            val color = if (index == days.lastIndex) AltiusColors.Ink else AltiusColors.Muted
            // A day without scrolling or without data still shows its place.
            repeat(count.coerceAtLeast(1)) { dot ->
                drawCircle(
                    color = if (count == 0) AltiusColors.Outline else color,
                    radius = radius,
                    center = Offset(x, size.height - step * (dot + 0.5f)),
                )
            }
        }
    }
}

private fun DayLevel.color(): Color = when (this) {
    DayLevel.UNKNOWN -> Color.Transparent
    DayLevel.OVER -> Color(0xFF1C1C1A)
    DayLevel.NEAR -> Color(0xFF3D3D3B)
    DayLevel.UNDER -> Color(0xFF86857F)
    DayLevel.FAR_UNDER -> AltiusColors.Ink
}

/** Weeks as columns, Monday on top. Brighter is further under the limits. */
@Composable
fun Heatmap(cells: List<DayLevel>, description: String, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(HEATMAP_WEEKS / 6f)
            .semantics { contentDescription = description },
    ) {
        val column = size.width / HEATMAP_WEEKS
        val row = size.height / 7
        val gap = 4.dp.toPx()
        val cell = Size(column - gap, row - gap)
        val corner = CornerRadius(4.dp.toPx())
        cells.forEachIndexed { day, level ->
            val topLeft = Offset(day / 7 * column + gap / 2, day % 7 * row + gap / 2)
            if (level == DayLevel.UNKNOWN) {
                drawRoundRect(AltiusColors.Outline, topLeft, cell, corner, style = Stroke(1.dp.toPx()))
            } else {
                drawRoundRect(level.color(), topLeft, cell, corner)
            }
        }
    }
}
