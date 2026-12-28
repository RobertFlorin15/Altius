package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.Equipment
import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.MuscleGroup
import io.github.robertflorin15.altius.core.data.SetRecord
import io.github.robertflorin15.altius.core.data.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val HOUR = 3_600_000L

class RecoveryTest {
    private val bench = Exercise(
        id = 1,
        name = "Bench press",
        primaryMuscle = MuscleGroup.CHEST,
        secondaryMuscles = "TRICEPS",
        equipment = Equipment.BARBELL,
    )
    private val exercises = mapOf(bench.id to bench)

    private fun sets(count: Int, endedAt: Long?, rir: Int? = null, type: SetType = SetType.WORKING) =
        List(count) { SetRecord(1, "Push", 0, endedAt, bench.id, type, 80.0, 8, rir) }

    @Test
    fun `four hard sets take two days, helpers less`() {
        assertEquals(48.0, recoveryHours(4.0), 0.0)
        assertEquals(30.0, recoveryHours(2.0), 0.0)
        assertEquals(72.0, recoveryHours(20.0), 0.0)
        assertEquals(0.0, recoveryHours(0.0), 0.0)
    }

    @Test
    fun `a muscle recovers over time`() {
        val records = sets(4, endedAt = HOUR)
        fun chest(hoursAfter: Int) = recovery(records, exercises, HOUR + hoursAfter * HOUR)[MuscleGroup.CHEST]!!

        assertEquals(Freshness.WORKED, chest(0).freshness)
        assertEquals(0.5, chest(24).rested, 0.001)
        assertEquals(Freshness.RECOVERING, chest(24).freshness)
        assertEquals(49 * HOUR, chest(24).readyAt)
        assertEquals(Freshness.READY, chest(48).freshness)
        assertNull(chest(48).readyAt)
    }

    @Test
    fun `untrained muscles are ready`() {
        val states = recovery(sets(4, endedAt = 0), exercises, at = HOUR)
        assertEquals(Freshness.READY, states[MuscleGroup.QUADS]!!.freshness)
        assertEquals(Freshness.WORKED, states[MuscleGroup.TRICEPS]!!.freshness)
    }

    @Test
    fun `easy sets recover sooner than sets to failure`() {
        val easy = recovery(sets(4, endedAt = 0, rir = 3), exercises, at = 0)
        val failure = recovery(sets(4, endedAt = 0, rir = 0), exercises, at = 0)
        assertEquals(39 * HOUR, easy[MuscleGroup.CHEST]!!.readyAt)
        assertEquals(57 * HOUR, failure[MuscleGroup.CHEST]!!.readyAt)
    }

    @Test
    fun `warm-ups and later workouts are ignored`() {
        val warmups = recovery(sets(4, endedAt = 0, type = SetType.WARMUP), exercises, at = 0)
        assertEquals(Freshness.READY, warmups[MuscleGroup.CHEST]!!.freshness)

        val future = sets(4, endedAt = 10 * HOUR).map { it.copy(startedAt = 9 * HOUR) }
        assertEquals(Freshness.READY, recovery(future, exercises, at = HOUR)[MuscleGroup.CHEST]!!.freshness)
    }

    @Test
    fun `a workout still going counts as just done, a forgotten one does not`() {
        val going = recovery(sets(1, endedAt = null), exercises, at = 2 * HOUR)
        assertEquals(0.0, going[MuscleGroup.CHEST]!!.rested, 0.0)

        val forgotten = recovery(sets(1, endedAt = null), exercises, at = 48 * HOUR)
        assertEquals(Freshness.READY, forgotten[MuscleGroup.CHEST]!!.freshness)
    }

    @Test
    fun `a region is as rested as its most tired muscle`() {
        val states = mapOf(
            MuscleGroup.QUADS to MuscleState(0.2, 10),
            MuscleGroup.CALVES to MuscleState(0.9, 20),
        )
        assertEquals(MuscleState(0.2, 20), states.region(Region.LEGS))
        assertEquals(MuscleState(), states.region(Region.CHEST))
    }
}
