package io.github.robertflorin15.altius.blocker

import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.Attempt
import io.github.robertflorin15.altius.core.data.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val MINUTE = 60_000L

class BlockGateTest {
    private val ended = mutableListOf<Attempt>()
    private var clock = 0L
    private val gate = BlockGate(
        ignoredPackages = SYSTEM_SURFACES,
        wallClock = { clock },
        onAttemptEnded = { ended += it },
    )

    /** An app screen comes forward, a few seconds after the last one. */
    private fun open(pkg: String, mode: AppMode? = null, isActivity: Boolean = true): AppMode? {
        clock += 5_000
        return gate.onWindow(pkg, isActivity, mode, clock)
    }

    private fun outcomes() = ended.map { it.packageName to it.outcome }

    @Test
    fun `paused app is stopped when opened`() {
        assertEquals(AppMode.PAUSE, open("insta", AppMode.PAUSE))
    }

    @Test
    fun `continue lasts while the user stays in the app`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta", minutes = 5, now = clock)
        assertNull(open("insta", AppMode.PAUSE))
        assertNull(open("insta", AppMode.PAUSE))
        assertEquals(listOf("insta" to Outcome.CONTINUED), outcomes())
        assertEquals(5, ended.single().chosenMin)
    }

    @Test
    fun `leaving the app ends continue`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta", minutes = 30, now = clock)
        open("launcher")
        assertEquals(0L, gate.millisLeft("insta", clock))
        assertEquals(AppMode.PAUSE, open("insta", AppMode.PAUSE))
    }

    @Test
    fun `a popup trailing the app after leaving does not stop it`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta", minutes = 5, now = clock)
        open("launcher")
        assertNull(open("insta", AppMode.PAUSE, isActivity = false))
        assertEquals(AppMode.PAUSE, open("insta", AppMode.PAUSE))
    }

    @Test
    fun `keyboards, overlays and system screens keep continue`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta", minutes = 5, now = clock)
        open("keyboard", isActivity = false)
        open("chat.bubble", isActivity = false)
        open("com.android.systemui", isActivity = false)
        open("com.google.android.permissioncontroller")
        assertNull(open("insta", AppMode.PAUSE))
    }

    @Test
    fun `locking the phone ends continue`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta", minutes = 30, now = clock)
        gate.onScreenOff()
        assertEquals(AppMode.PAUSE, open("insta", AppMode.PAUSE))
    }

    @Test
    fun `the pause comes back when the time is up`() {
        open("insta", AppMode.PAUSE)
        val start = clock
        gate.allow("insta", minutes = 1, now = start)
        assertNull(gate.onWindow("insta", true, AppMode.PAUSE, start + MINUTE - 1))
        assertEquals(AppMode.PAUSE, gate.onWindow("insta", true, AppMode.PAUSE, start + MINUTE))
    }

    @Test
    fun `time left is counted down per app`() {
        gate.allow("insta", minutes = 2, now = 1_000)
        assertEquals(2 * MINUTE, gate.millisLeft("insta", 1_000))
        assertEquals(MINUTE, gate.millisLeft("insta", 1_000 + MINUTE))
        assertEquals(0L, gate.millisLeft("insta", 1_000 + 3 * MINUTE))
        assertEquals(0L, gate.millisLeft("tiktok", 1_000))
    }

    @Test
    fun `keyboards, overlays and system screens do not end an open attempt`() {
        open("insta", AppMode.PAUSE)
        open("keyboard", isActivity = false)
        open("chat.bubble", isActivity = false)
        open("com.android.systemui", isActivity = false)
        open("com.google.android.permissioncontroller")
        assertEquals(emptyList<Attempt>(), ended)
    }

    @Test
    fun `block ignores an earlier continue`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta", minutes = 30, now = clock)
        assertEquals(AppMode.BLOCK, open("insta", AppMode.BLOCK))
    }

    @Test
    fun `allowed and unruled apps are left alone`() {
        assertNull(open("notes"))
        assertNull(open("notes", AppMode.ALLOW))
        assertEquals(emptyList<Attempt>(), ended)
    }

    @Test
    fun `nothing is relaunched while the screen covers the app`() {
        open("insta", AppMode.BLOCK)
        gate.onBlockerVisible("insta")
        assertNull(open("insta", AppMode.BLOCK))
    }

    @Test
    fun `a second screen from the app is covered again, as the same attempt`() {
        // Chrome starts its first-run screen on top of ours, a moment after opening.
        assertEquals(AppMode.BLOCK, gate.onWindow("chrome", true, AppMode.BLOCK, 1_000))
        gate.onBlockerVisible("chrome")
        gate.onBlockerHidden("chrome")
        assertEquals(AppMode.BLOCK, gate.onWindow("chrome", true, AppMode.BLOCK, 1_350))
        assertEquals(emptyList<Attempt>(), ended)
    }

    @Test
    fun `leaving without choosing counts as one close`() {
        open("insta", AppMode.PAUSE)
        val started = clock
        open("launcher")
        open("notes")
        assertEquals(listOf("insta" to Outcome.CLOSED), outcomes())
        assertEquals(started, ended.single().at)
        assertNull(ended.single().chosenMin)
    }

    @Test
    fun `moving to another ruled app ends the first attempt`() {
        open("insta", AppMode.PAUSE)
        assertEquals(AppMode.BLOCK, open("tiktok", AppMode.BLOCK))
        open("launcher")
        assertEquals(listOf("insta" to Outcome.CLOSED, "tiktok" to Outcome.CLOSED), outcomes())
    }

    @Test
    fun `a choice on an old screen is not counted twice`() {
        open("insta", AppMode.PAUSE)
        open("phone")
        gate.allow("insta", minutes = 5, now = clock)
        assertEquals(listOf("insta" to Outcome.CLOSED), outcomes())
    }

    @Test
    fun `late events right after closing are ignored`() {
        gate.onWindow("insta", true, AppMode.BLOCK, 1_000)
        gate.close("insta", now = 2_000)
        assertNull(gate.onWindow("insta", true, AppMode.BLOCK, 2_200))
        assertEquals(listOf("insta" to Outcome.CLOSED), outcomes())
    }

    @Test
    fun `reopening right after closing is stopped at once`() {
        gate.onWindow("insta", true, AppMode.BLOCK, 1_000)
        gate.close("insta", now = 2_000)
        gate.onWindow("launcher", true, null, 2_100)
        assertEquals(AppMode.BLOCK, gate.onWindow("insta", true, AppMode.BLOCK, 2_300))
    }
}
