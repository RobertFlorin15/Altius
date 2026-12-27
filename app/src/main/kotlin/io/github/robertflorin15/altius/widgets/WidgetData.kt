package io.github.robertflorin15.altius.widgets

import android.content.Context
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.DailyUsage
import io.github.robertflorin15.altius.core.data.startOfToday
import io.github.robertflorin15.altius.stats.chartDays
import io.github.robertflorin15.altius.stats.daysWithToday
import io.github.robertflorin15.altius.stats.heatmapStart
import io.github.robertflorin15.altius.stats.todayRows
import io.github.robertflorin15.altius.stats.totalMinutes
import io.github.robertflorin15.altius.usage.UsageReader
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** How far back the widest heatmap widget reaches. */
const val WIDGET_MAX_WEEKS = 26
private const val WIDGET_CHART_DAYS = 7

/** Everything the three widgets show. [usedMin] is null without "Usage access". */
data class WidgetData(
    val today: LocalDate,
    val hasRules: Boolean,
    val hasLimits: Boolean,
    val usedMin: Int?,
    /** The last 7 days, oldest first, today last. */
    val week: List<Int?>,
    val days: Map<LocalDate, List<DailyUsage>>,
    val opens: Int,
    val closed: Int,
)

suspend fun loadWidgetData(context: Context): WidgetData {
    val database = context.altius.database
    val today = LocalDate.now()
    val since = startOfToday()
    val rules = database.rules().observeAll().first()
    val saved = database.dailyUsage().observeSince(heatmapStart(today, WIDGET_MAX_WEEKS).toEpochDay()).first()
    val todayRows = UsageReader(context).usedToday()?.let { todayRows(today, it, rules) }
    val used = todayRows?.let(::totalMinutes)
    val past = daysWithToday(saved, today, emptyList())
    return WidgetData(
        today = today,
        hasRules = rules.isNotEmpty(),
        hasLimits = rules.any { it.dailyLimitMin != null },
        usedMin = used,
        week = chartDays(past, today).takeLast(WIDGET_CHART_DAYS - 1) + used,
        days = daysWithToday(saved, today, todayRows.orEmpty()),
        opens = database.attempts().observeCountSince(since).first(),
        closed = database.attempts().observeClosedSince(since).first(),
    )
}
