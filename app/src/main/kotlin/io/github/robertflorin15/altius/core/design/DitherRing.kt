package io.github.robertflorin15.altius.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private const val CELLS = 52
internal const val RING_INNER_RADIUS = 0.56f

/** 4x4 Bayer matrix for ordered dithering, the look of the reference images. */
private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/**
 * Whether the dot at ([column], [row]) of a [cells] x [cells] grid is lit.
 * Radii are relative to half the grid, so the ring looks the same at any size.
 */
internal fun isRingDotLit(column: Int, row: Int, cells: Int): Boolean {
    val half = cells / 2f
    val x = column + 0.5f - half
    val y = row + 0.5f - half
    val radius = hypot(x, y) / half
    if (radius < RING_INNER_RADIUS || radius > 1f) return false
    val swirl = 0.5f + 0.5f * sin(radius * 13.3f + atan2(y, x) * 2f)
    val edgeFade = min(1f, (radius - RING_INNER_RADIUS) / 0.17f) * min(1f, (1f - radius) / 0.14f)
    return swirl * edgeFade > (bayer[(row % 4) * 4 + (column % 4)] + 0.5f) / 16f
}

/** The dotted swirl ring from the pause screen mockup. */
@Composable
fun DitherRing(modifier: Modifier = Modifier, color: Color = AltiusColors.Ink) {
    Canvas(modifier) {
        val cell = size.minDimension / CELLS
        val dot = Size(cell / 2, cell / 2)
        for (row in 0 until CELLS) {
            for (column in 0 until CELLS) {
                if (isRingDotLit(column, row, CELLS)) {
                    drawRect(color, topLeft = Offset(column * cell, row * cell), size = dot)
                }
            }
        }
    }
}
