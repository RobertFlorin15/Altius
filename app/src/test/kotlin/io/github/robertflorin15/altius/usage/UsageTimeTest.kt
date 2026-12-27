package io.github.robertflorin15.altius.usage

import io.github.robertflorin15.altius.usage.UsageEvent.Type.PAUSED
import io.github.robertflorin15.altius.usage.UsageEvent.Type.RESUMED
import io.github.robertflorin15.altius.usage.UsageEvent.Type.SCREEN_OFF
import io.github.robertflorin15.altius.usage.UsageEvent.Type.STOPPED
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageTimeTest {
    private fun event(type: UsageEvent.Type, time: Long, pkg: String = "insta", screen: String = "Main") =
        UsageEvent(type, time, pkg, screen)

    private fun insta(vararg events: UsageEvent): Long =
        foregroundMillis(events.asSequence(), from = 0, to = 1_000)["insta"] ?: 0L

    @Test
    fun `adds up every visit`() {
        assertEquals(
            300L,
            insta(event(RESUMED, 100), event(PAUSED, 200), event(RESUMED, 500), event(PAUSED, 700)),
        )
    }

    @Test
    fun `an app still in front counts until now`() {
        assertEquals(400L, insta(event(RESUMED, 600)))
    }

    @Test
    fun `an app in front at the start counts from the start`() {
        assertEquals(250L, insta(event(PAUSED, 250)))
    }

    @Test
    fun `a late stop of an old screen does not count`() {
        assertEquals(0L, insta(event(STOPPED, 250)))
    }

    @Test
    fun `moving between two screens of one app is one visit`() {
        assertEquals(
            300L,
            insta(
                event(RESUMED, 100, screen = "Feed"),
                event(PAUSED, 200, screen = "Feed"),
                event(RESUMED, 200, screen = "Reel"),
                event(STOPPED, 210, screen = "Feed"),
                event(PAUSED, 400, screen = "Reel"),
            ),
        )
    }

    @Test
    fun `screen off stops the clock`() {
        assertEquals(100L, insta(event(RESUMED, 100), event(SCREEN_OFF, 200)))
    }

    @Test
    fun `apps are counted separately`() {
        val times = foregroundMillis(
            sequenceOf(
                event(RESUMED, 0),
                event(PAUSED, 100),
                event(RESUMED, 100, pkg = "tiktok"),
                event(PAUSED, 400, pkg = "tiktok"),
            ),
            from = 0,
            to = 1_000,
        )
        assertEquals(mapOf("insta" to 100L, "tiktok" to 300L), times)
    }

    @Test
    fun `days are counted only when the log covers them from the start`() {
        val day = 86_400_000L
        val first = LocalDate.ofEpochDay(1)
        val times = usagePerDay(
            listOf(
                event(RESUMED, day + 100),
                event(PAUSED, day + 200),
                event(RESUMED, 2 * day - 50),
                event(PAUSED, 2 * day + 30),
            ),
            days = listOf(first, first.plusDays(1), first.plusDays(2)),
            zone = ZoneOffset.UTC,
        )
        // Day 1 starts before the log does. Day 2 gets the visit that crossed midnight.
        assertEquals(mapOf(first.plusDays(1) to mapOf("insta" to 30L), first.plusDays(2) to emptyMap()), times)
    }
}
