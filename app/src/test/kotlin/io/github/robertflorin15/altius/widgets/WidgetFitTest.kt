package io.github.robertflorin15.altius.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetFitTest {
    @Test
    fun `a wider heatmap shows more weeks`() {
        assertEquals(18, weeksThatFit(width = 180f, height = 70f))
        assertEquals(8, weeksThatFit(width = 80f, height = 70f))
    }

    @Test
    fun `weeks stay between one and the saved history`() {
        assertEquals(1, weeksThatFit(width = 5f, height = 70f))
        assertEquals(1, weeksThatFit(width = 100f, height = 0f))
        assertEquals(WIDGET_MAX_WEEKS, weeksThatFit(width = 900f, height = 70f))
    }

    @Test
    fun `one dot per open while they fit`() {
        assertEquals(ClosedDots(filled = 11, total = 17), closedDots(closed = 11, opens = 17, capacity = 24))
        assertEquals(ClosedDots(0, 0), closedDots(closed = 0, opens = 0, capacity = 24))
    }

    @Test
    fun `too many opens show the share that was closed`() {
        assertEquals(ClosedDots(filled = 14, total = 24), closedDots(closed = 90, opens = 153, capacity = 24))
        assertEquals(ClosedDots(filled = 24, total = 24), closedDots(closed = 100, opens = 100, capacity = 24))
    }
}
