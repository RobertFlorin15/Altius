package io.github.robertflorin15.altius.blocker

import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.Attempt
import io.github.robertflorin15.altius.core.data.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockGateTest {
    private val ended = mutableListOf<Attempt>()
    private var clock = 0L
    private val gate = BlockGate(
        ignoredPackages = SYSTEM_SURFACES + "altius",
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
    fun `continue lasts until another app comes forward`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta")
        assertNull(open("insta", AppMode.PAUSE))
        assertNull(open("insta", AppMode.PAUSE))

        open("launcher")
        assertEquals(AppMode.PAUSE, open("insta", AppMode.PAUSE))
        assertEquals(listOf("insta" to Outcome.CONTINUED), outcomes())
    }

    @Test
    fun `keyboards, overlays and system screens do not count as leaving`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta")

        open("keyboard", isActivity = false)
        open("chat.bubble", isActivity = false)
        open("com.android.systemui", isActivity = false)
        open("com.google.android.permissioncontroller")
        open("altius")

        assertNull(open("insta", AppMode.PAUSE))
    }

    @Test
    fun `system screens do not end an open attempt`() {
        open("insta", AppMode.PAUSE)
        open("com.android.systemui", isActivity = false)
        open("com.google.android.permissioncontroller")
        assertEquals(emptyList<Attempt>(), ended)
    }

    @Test
    fun `block ignores an earlier continue`() {
        open("insta", AppMode.PAUSE)
        gate.allow("insta")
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
        gate.allow("insta")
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
