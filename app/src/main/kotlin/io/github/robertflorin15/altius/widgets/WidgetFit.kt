package io.github.robertflorin15.altius.widgets

/** Week columns that fit a grid of this size with 7 square rows. */
fun weeksThatFit(width: Float, height: Float): Int =
    if (height <= 0f) 1 else (width / (height / 7f)).toInt().coerceIn(1, WIDGET_MAX_WEEKS)

/** Dots on the "Closed" widget: [filled] of [total] are closed attempts. */
data class ClosedDots(val filled: Int, val total: Int)

/** One dot per open. With more opens than [capacity], the dots show the share. */
fun closedDots(closed: Int, opens: Int, capacity: Int): ClosedDots = when {
    opens <= 0 || capacity <= 0 -> ClosedDots(0, 0)
    opens <= capacity -> ClosedDots(closed, opens)
    else -> ClosedDots((closed * capacity + opens / 2) / opens, capacity)
}
