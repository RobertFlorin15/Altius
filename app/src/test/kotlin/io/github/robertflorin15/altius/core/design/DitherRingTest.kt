package io.github.robertflorin15.altius.core.design

import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Test

class DitherRingTest {
    private val cells = 52

    private val litRadii: List<Float> = buildList {
        val half = cells / 2f
        for (row in 0 until cells) {
            for (column in 0 until cells) {
                if (isRingDotLit(column, row, cells)) {
                    add(hypot(column + 0.5f - half, row + 0.5f - half) / half)
                }
            }
        }
    }

    @Test
    fun `ring leaves the center empty and stays inside the grid`() {
        assertTrue(litRadii.all { it in RING_INNER_RADIUS..1f })
    }

    @Test
    fun `ring has enough dots to read as a ring`() {
        assertTrue("only ${litRadii.size} dots", litRadii.size > 300)
    }
}
