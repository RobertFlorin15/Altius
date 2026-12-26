package io.github.robertflorin15.altius.blocker

import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.AppRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitsTest {
    private val limited = AppRule("insta", AppMode.ALLOW, dailyLimitMin = 30)

    @Test
    fun `counts down to the limit`() {
        assertEquals(10 * 60_000L, limited.millisUntilLimit(20 * 60_000L))
        assertFalse(limited.isOverLimit(29 * 60_000L))
        assertTrue(limited.isOverLimit(30 * 60_000L))
    }

    @Test
    fun `no limit or no usage data never blocks`() {
        assertNull(AppRule("insta", AppMode.PAUSE).millisUntilLimit(5 * 60 * 60_000L))
        assertNull(limited.millisUntilLimit(null))
        assertFalse(limited.isOverLimit(null))
    }
}
