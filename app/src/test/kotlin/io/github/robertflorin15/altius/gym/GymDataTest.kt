package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.AppRule
import io.github.robertflorin15.altius.core.data.Backup
import io.github.robertflorin15.altius.core.data.ExerciseFlag
import io.github.robertflorin15.altius.core.data.FlagType
import io.github.robertflorin15.altius.core.data.SetLog
import io.github.robertflorin15.altius.core.data.SetRecord
import io.github.robertflorin15.altius.core.data.SetType
import io.github.robertflorin15.altius.core.data.decodeBackup
import io.github.robertflorin15.altius.core.data.encodeBackup
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GymDataTest {
    @Test
    fun `a backup comes back as it was`() {
        val backup = Backup(
            rules = listOf(AppRule("insta", AppMode.PAUSE, 30)),
            exercises = EXERCISE_LIBRARY.take(2),
            sets = listOf(SetLog(1, 2, 0, SetType.WORKING, 82.5, 8, rir = 1, done = true)),
            flags = listOf(ExerciseFlag(2, FlagType.JOINT_DISCOMFORT, "left shoulder")),
        )
        assertEquals(backup, decodeBackup(encodeBackup(backup)))
    }

    @Test
    fun `other files are refused`() {
        assertThrows(Exception::class.java) { decodeBackup("{}x") }
        assertThrows(IllegalArgumentException::class.java) { decodeBackup("""{"app":"other","format":1}""") }
        assertThrows(IllegalArgumentException::class.java) { decodeBackup("""{"app":"altius","format":2}""") }
        // A field this version does not know would be lost, so the file is refused.
        assertThrows(Exception::class.java) { decodeBackup("""{"app":"altius","format":1,"meals":[]}""") }
    }

    @Test
    fun `the CSV has one row per set and safe cells`() {
        val set = SetRecord(1, "Push, heavy", 0, 1, 7, SetType.WORKING, 82.5, 8, 2)
        val csv = workoutsCsv(listOf(set, set.copy(reps = 7, rir = null)), mapOf(7L to "=cmd"), ZoneOffset.UTC)
        assertEquals(
            "date,time,workout,exercise,set,type,weight_kg,reps,rir\n" +
                "1970-01-01,00:00,\"Push, heavy\",'=cmd,1,working,82.5,8,2\n" +
                "1970-01-01,00:00,\"Push, heavy\",'=cmd,2,working,82.5,7,\n",
            csv,
        )
    }

    @Test
    fun `weights read and write with a point or a comma`() {
        assertEquals("80", formatKg(80.0))
        assertEquals("82.5", formatKg(82.5))
        assertEquals("1.25", formatKg(1.25))
        assertEquals(82.5, parseKg(" 82,5 ")!!, 0.0)
        assertNull(parseKg("heavy"))
        assertNull(parseKg("-5"))
    }

    @Test
    fun `the sample split only uses library exercises`() {
        val names = EXERCISE_LIBRARY.map { it.name }
        assertEquals(names.size, names.toSet().size)
        assertTrue(SAMPLE_SPLIT.values.flatMap { it.second }.all { it.name in names })
    }
}
