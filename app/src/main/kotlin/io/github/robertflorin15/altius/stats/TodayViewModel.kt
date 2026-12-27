package io.github.robertflorin15.altius.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.DailyUsage
import io.github.robertflorin15.altius.core.data.startOfToday
import io.github.robertflorin15.altius.rules.InstalledApp
import io.github.robertflorin15.altius.rules.rulableApps
import io.github.robertflorin15.altius.usage.UsageReader
import io.github.robertflorin15.altius.usage.saveFinishedDays
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppTime(val app: InstalledApp, val minutes: Int)

/** "Scroll" is time on the apps in Rules. Time fields are null without "Usage access". */
data class TodayState(
    val opens: Int,
    val closed: Int,
    val hasRules: Boolean,
    val hasLimits: Boolean,
    val scrollMin: Int?,
    val averageMin: Int?,
    /** Oldest first, today last. */
    val chart: List<Int?>,
    val heatmap: List<DayLevel>,
    val apps: List<AppTime>,
)

/** What is read from the system each time the screen is shown. */
private data class Snapshot(
    val today: LocalDate,
    val used: Map<String, Long>?,
    val installed: List<InstalledApp>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.altius.database
    private val usageReader = UsageReader(application)
    private val snapshot = MutableStateFlow<Snapshot?>(null)

    /** Null while loading. */
    val state = snapshot.flatMapLatest { now ->
        if (now == null) return@flatMapLatest flowOf(null)
        val since = startOfToday()
        combine(
            database.attempts().observeCountSince(since),
            database.attempts().observeClosedSince(since),
            database.rules().observeAll(),
            database.dailyUsage().observeSince(heatmapStart(now.today).toEpochDay()),
        ) { opens, closed, rules, rows ->
            val ruled = rules.associateBy { it.packageName }
            val todayRows = now.used?.let { used ->
                ruled.values.map {
                    DailyUsage(now.today.toEpochDay(), it.packageName, used[it.packageName] ?: 0, it.dailyLimitMin)
                }
            }
            val past = rows.groupBy { LocalDate.ofEpochDay(it.date) }
            val days = if (todayRows.isNullOrEmpty()) past else past + (now.today to todayRows)
            val scroll = todayRows?.let { list -> (list.sumOf { it.millis } / 60_000).toInt() }
            TodayState(
                opens = opens,
                closed = closed,
                hasRules = rules.isNotEmpty(),
                hasLimits = rules.any { it.dailyLimitMin != null },
                scrollMin = scroll,
                averageMin = dailyAverage(past, now.today),
                chart = chartDays(past, now.today) + scroll,
                heatmap = heatmap(days, now.today),
                apps = now.installed
                    .filter { it.packageName in ruled }
                    .map { AppTime(it, ((now.used?.get(it.packageName) ?: 0L) / 60_000).toInt()) }
                    .sortedByDescending { it.minutes },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The day, the usage and the apps may have changed since the screen was last shown. */
    fun refresh() {
        viewModelScope.launch {
            saveFinishedDays(getApplication())
            snapshot.value = withContext(Dispatchers.IO) {
                Snapshot(LocalDate.now(), usageReader.usedToday(), rulableApps(getApplication()))
            }
        }
    }
}
