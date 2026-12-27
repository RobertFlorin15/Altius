package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyShapeTest {
    @Test
    fun `every muscle is drawn on the front or the back`() {
        val drawn = (Body.front + Body.back).mapNotNull { it.muscle }.toSet()
        assertEquals(MuscleGroup.entries.toSet(), drawn)
    }

    @Test
    fun `both sides of the body match`() {
        listOf(Body.front, Body.back).forEach { dots ->
            val at = dots.associateBy { it.x to it.y }
            dots.forEach { dot -> assertEquals(dot.muscle, at[Body.WIDTH - dot.x to dot.y]?.muscle) }
        }
    }

    @Test
    fun `dots stay inside the box`() {
        assertTrue((Body.front + Body.back).all { it.x in 0f..Body.WIDTH && it.y in 0f..Body.HEIGHT })
    }
}
