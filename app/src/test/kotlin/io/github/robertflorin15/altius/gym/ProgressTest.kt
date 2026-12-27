package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.SetRecord
import io.github.robertflorin15.altius.core.data.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val BENCH = 1L

private fun set(
    weight: Double,
    reps: Int,
    session: Long = 1,
    type: SetType = SetType.WORKING,
    exercise: Long = BENCH,
) = SetRecord(session, "Push", session * 1_000, session * 1_000 + 500, exercise, type, weight, reps, null)

class ProgressTest {
    private val past = listOf(set(40.0, 10, type = SetType.WARMUP), set(80.0, 8), set(80.0, 8), set(75.0, 10))

    @Test
    fun `the first workout sets no records`() {
        assertEquals(emptySet<Record>(), setRecords(100.0, 5, emptyList(), emptyList()))
    }

    @Test
    fun `more weight is a weight record`() {
        assertEquals(setOf(Record.WEIGHT, Record.E1RM), setRecords(82.5, 8, past, emptyList()))
    }

    @Test
    fun `more reps at a weight is a rep record`() {
        assertEquals(setOf(Record.REPS, Record.E1RM), setRecords(80.0, 9, past, emptyList()))
        // 75 x 11 beats the reps at 75, but not the estimate of 85 x 8.
        assertEquals(setOf(Record.REPS), setRecords(75.0, 11, past + set(85.0, 8), emptyList()))
    }

    @Test
    fun `doing it again is no record`() {
        assertEquals(emptySet<Record>(), setRecords(80.0, 8, past, emptyList()))
        assertEquals(emptySet<Record>(), setRecords(82.5, 8, past, listOf(82.5 to 8)))
    }

    @Test
    fun `warm-ups do not count`() {
        val only = listOf(set(40.0, 10, type = SetType.WARMUP))
        assertEquals(emptySet<Record>(), setRecords(80.0, 8, only, emptyList()))
    }

    @Test
    fun `bodyweight exercises can set rep records`() {
        assertEquals(setOf(Record.REPS), setRecords(0.0, 11, listOf(set(0.0, 10)), emptyList()))
    }

    @Test
    fun `volume is compared workout by workout`() {
        val history = past + set(80.0, 8, session = 2)
        assertTrue(isVolumeRecord(80.0 * 8 * 2 + 750 + 1, history))
        assertFalse(isVolumeRecord(80.0 * 8 * 2 + 750, history))
        assertFalse(isVolumeRecord(500.0, emptyList()))
    }

    @Test
    fun `last time is the latest workout with the exercise`() {
        val records = listOf(set(70.0, 8, 1), set(80.0, 8, 2), set(20.0, 10, 3, exercise = 2))
        assertEquals(listOf(80.0), lastSets(records, BENCH).map { it.weight })
        assertEquals(emptyList<SetRecord>(), lastSets(records, 9))
    }

    @Test
    fun `the plan repeats last time`() {
        val plan = plannedSets(past, targetSets = 4, repMin = 6)
        assertEquals(
            listOf(
                PlannedSet(SetType.WARMUP, 40.0, 10),
                PlannedSet(SetType.WORKING, 80.0, 8),
                PlannedSet(SetType.WORKING, 80.0, 8),
                PlannedSet(SetType.WORKING, 75.0, 10),
                PlannedSet(SetType.WORKING, 75.0, 10),
            ),
            plan,
        )
        assertEquals(2, plannedSets(past, targetSets = 1, repMin = 6).size)
    }

    @Test
    fun `without history the plan is empty weights`() {
        assertEquals(List(3) { PlannedSet(SetType.WORKING, 0.0, 6) }, plannedSets(emptyList(), 3, 6))
    }

    @Test
    fun `add weight once every set reached the top of the range`() {
        val full = listOf(set(80.0, 8), set(80.0, 9))
        assertEquals(Suggestion.Weight(82.5), suggestion(full, repMax = 8))
        assertNull(suggestion(full, repMax = 9))
        assertEquals(Suggestion.Rep, suggestion(listOf(set(0.0, 12)), repMax = 12))
        assertNull(suggestion(emptyList(), repMax = 8))
    }
}
