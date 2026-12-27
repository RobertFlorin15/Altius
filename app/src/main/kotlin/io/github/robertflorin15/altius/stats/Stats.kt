package io.github.robertflorin15.altius.stats

import io.github.robertflorin15.altius.core.data.DailyUsage
import java.time.DayOfWeek
import java.time.LocalDate

const val HEATMAP_WEEKS = 12
const val CHART_DAYS = 14
private const val AVERAGE_DAYS = 7

/** How a day went against the daily limits, from worst to best. */
enum class DayLevel { UNKNOWN, OVER, NEAR, UNDER, FAR_UNDER }

/** Only apps with a limit count. One app at its limit makes the day "over". */
fun dayLevel(rows: List<DailyUsage>): DayLevel {
    val limited = rows.mapNotNull { row -> row.limitMin?.let { row.millis to it * 60_000L } }
    if (limited.isEmpty()) return DayLevel.UNKNOWN
    if (limited.any { (used, limit) -> used >= limit }) return DayLevel.OVER
    val share = limited.sumOf { it.first }.toDouble() / limited.sumOf { it.second }
    return when {
        share <= 0.5 -> DayLevel.FAR_UNDER
        share <= 0.8 -> DayLevel.UNDER
        else -> DayLevel.NEAR
    }
}

/** The Monday that starts the first column of the heatmap. */
fun heatmapStart(today: LocalDate): LocalDate =
    today.with(DayOfWeek.MONDAY).minusWeeks(HEATMAP_WEEKS - 1L)

/** One level per day, Monday first, from [heatmapStart] to [today]. */
fun heatmap(days: Map<LocalDate, List<DailyUsage>>, today: LocalDate): List<DayLevel> =
    generateSequence(heatmapStart(today)) { it.plusDays(1) }
        .takeWhile { it <= today }
        .map { dayLevel(days[it].orEmpty()) }
        .toList()

private fun minutes(rows: List<DailyUsage>): Int = (rows.sumOf { it.millis } / 60_000).toInt()

/** Minutes for the finished days shown in the chart, oldest first. Null if unknown. */
fun chartDays(days: Map<LocalDate, List<DailyUsage>>, today: LocalDate): List<Int?> =
    (CHART_DAYS - 1 downTo 1).map { ago -> days[today.minusDays(ago.toLong())]?.let(::minutes) }

/** Average minutes over the saved days of the past week. Null without any. */
fun dailyAverage(days: Map<LocalDate, List<DailyUsage>>, today: LocalDate): Int? {
    val known = (1..AVERAGE_DAYS).mapNotNull { days[today.minusDays(it.toLong())]?.let(::minutes) }
    return if (known.isEmpty()) null else known.sum() / known.size
}

/** How many of [height] dots a day gets. Any use shows at least one. */
fun dotCount(minutes: Int, max: Int, height: Int): Int =
    if (minutes <= 0 || max <= 0) 0 else ((minutes * height + max / 2) / max).coerceIn(1, height)
