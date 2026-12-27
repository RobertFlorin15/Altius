package io.github.robertflorin15.altius.stats

import io.github.robertflorin15.altius.core.data.AppRule
import io.github.robertflorin15.altius.core.data.DailyUsage
import java.time.DayOfWeek
import java.time.LocalDate

const val HEATMAP_WEEKS = 12
const val CHART_DAYS = 14
private const val AVERAGE_DAYS = 7

/** A full column of dots is at least this long, so a few minutes stay a few dots. */
const val CHART_MIN_SCALE = 60

/** Today's use of the apps in [rules], in the same shape as the saved days. */
fun todayRows(today: LocalDate, used: Map<String, Long>, rules: List<AppRule>): List<DailyUsage> =
    rules.map { DailyUsage(today.toEpochDay(), it.packageName, used[it.packageName] ?: 0, it.dailyLimitMin) }

/** Saved days by date, with today's rows added when there are any. */
fun daysWithToday(
    saved: List<DailyUsage>,
    today: LocalDate,
    todayRows: List<DailyUsage>,
): Map<LocalDate, List<DailyUsage>> {
    val past = saved.groupBy { LocalDate.ofEpochDay(it.date) }
    return if (todayRows.isEmpty()) past else past + (today to todayRows)
}

fun totalMinutes(rows: List<DailyUsage>): Int = (rows.sumOf { it.millis } / 60_000).toInt()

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
fun heatmapStart(today: LocalDate, weeks: Int = HEATMAP_WEEKS): LocalDate =
    today.with(DayOfWeek.MONDAY).minusWeeks(weeks - 1L)

/** One level per day, Monday first, from [heatmapStart] to [today]. */
fun heatmap(
    days: Map<LocalDate, List<DailyUsage>>,
    today: LocalDate,
    weeks: Int = HEATMAP_WEEKS,
): List<DayLevel> =
    generateSequence(heatmapStart(today, weeks)) { it.plusDays(1) }
        .takeWhile { it <= today }
        .map { dayLevel(days[it].orEmpty()) }
        .toList()

/** Minutes for the finished days shown in the chart, oldest first. Null if unknown. */
fun chartDays(days: Map<LocalDate, List<DailyUsage>>, today: LocalDate): List<Int?> =
    (CHART_DAYS - 1 downTo 1).map { ago -> days[today.minusDays(ago.toLong())]?.let(::totalMinutes) }

/** Average minutes over the saved days of the past week. Null without any. */
fun dailyAverage(days: Map<LocalDate, List<DailyUsage>>, today: LocalDate): Int? {
    val known = (1..AVERAGE_DAYS).mapNotNull { days[today.minusDays(it.toLong())]?.let(::totalMinutes) }
    return if (known.isEmpty()) null else known.sum() / known.size
}

/** How many of [height] dots a day gets. Any use shows at least one. */
fun dotCount(minutes: Int, max: Int, height: Int): Int =
    if (minutes <= 0 || max <= 0) 0 else ((minutes * height + max / 2) / max).coerceIn(1, height)
