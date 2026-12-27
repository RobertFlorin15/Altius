package io.github.robertflorin15.altius.stats

import io.github.robertflorin15.altius.core.data.DailyUsage
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsTest {
    /** A Sunday. */
    private val today = LocalDate.of(2026, 12, 27)

    private fun row(minutes: Int, limit: Int? = null, pkg: String = "insta") =
        DailyUsage(today.toEpochDay(), pkg, minutes * 60_000L, limit)

    @Test
    fun `further under the limit is a better day`() {
        assertEquals(DayLevel.FAR_UNDER, dayLevel(listOf(row(15, limit = 30))))
        assertEquals(DayLevel.UNDER, dayLevel(listOf(row(24, limit = 30))))
        assertEquals(DayLevel.NEAR, dayLevel(listOf(row(29, limit = 30))))
        assertEquals(DayLevel.OVER, dayLevel(listOf(row(30, limit = 30))))
    }

    @Test
    fun `one app at its limit makes the day over`() {
        assertEquals(DayLevel.OVER, dayLevel(listOf(row(30, limit = 30), row(0, limit = 90, pkg = "tiktok"))))
    }

    @Test
    fun `apps without a limit do not count`() {
        assertEquals(DayLevel.FAR_UNDER, dayLevel(listOf(row(5, limit = 30), row(300, pkg = "tiktok"))))
        assertEquals(DayLevel.UNKNOWN, dayLevel(listOf(row(5))))
        assertEquals(DayLevel.UNKNOWN, dayLevel(emptyList()))
    }

    @Test
    fun `the heatmap runs from a Monday to today`() {
        assertEquals(DayOfWeek.MONDAY, heatmapStart(today).dayOfWeek)
        assertEquals(HEATMAP_WEEKS * 7, heatmap(emptyMap(), today).size)
        // On a Monday only the first cell of the last column exists.
        assertEquals((HEATMAP_WEEKS - 1) * 7 + 1, heatmap(emptyMap(), today.plusDays(1)).size)
    }

    @Test
    fun `the chart keeps unknown days empty`() {
        val days = mapOf(today.minusDays(1) to listOf(row(10), row(5, pkg = "tiktok")))
        val chart = chartDays(days, today)
        assertEquals(CHART_DAYS - 1, chart.size)
        assertEquals(15, chart.last())
        assertNull(chart.first())
    }

    @Test
    fun `the average covers saved days of the past week`() {
        val days = mapOf(
            today to listOf(row(500)),
            today.minusDays(1) to listOf(row(10)),
            today.minusDays(7) to listOf(row(30)),
            today.minusDays(8) to listOf(row(500)),
        )
        assertEquals(20, dailyAverage(days, today))
        assertNull(dailyAverage(emptyMap(), today))
    }

    @Test
    fun `any use shows at least one dot`() {
        assertEquals(0, dotCount(0, max = 100, height = 12))
        assertEquals(1, dotCount(1, max = 600, height = 12))
        assertEquals(6, dotCount(50, max = 100, height = 12))
        assertEquals(12, dotCount(100, max = 100, height = 12))
    }
}
