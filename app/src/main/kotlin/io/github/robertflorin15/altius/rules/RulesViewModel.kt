package io.github.robertflorin15.altius.rules

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.AppRule
import io.github.robertflorin15.altius.usage.UsageReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** [usedTodayMin] is null without "Usage access". */
data class ManagedApp(val app: InstalledApp, val rule: AppRule, val usedTodayMin: Int?)

/** [managed] have a rule; [available] can still be added. */
data class RulesState(
    val managed: List<ManagedApp>,
    val available: List<InstalledApp>,
    val hasUsageAccess: Boolean,
)

private data class Usage(val millis: Map<String, Long>?)

class RulesViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = application.altius.database.rules()
    private val usageReader = UsageReader(application)
    private val installed = MutableStateFlow<List<InstalledApp>?>(null)
    private val usage = MutableStateFlow(Usage(null))

    /** Null while loading. */
    val state = combine(dao.observeAll(), installed, usage) { rules, apps, used ->
        if (apps == null) return@combine null
        val byPackage = rules.associateBy { it.packageName }
        RulesState(
            managed = apps.mapNotNull { app ->
                byPackage[app.packageName]?.let { rule ->
                    val minutes = used.millis?.let { ((it[app.packageName] ?: 0L) / 60_000).toInt() }
                    ManagedApp(app, rule, minutes)
                }
            },
            available = apps.filter { it.packageName !in byPackage },
            hasUsageAccess = used.millis != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Apps, their use today and usage access can change while Altius is in the background. */
    fun refresh() {
        viewModelScope.launch {
            installed.value = withContext(Dispatchers.IO) { rulableApps(getApplication()) }
            usage.value = withContext(Dispatchers.IO) { Usage(usageReader.usedToday()) }
        }
    }

    /** A new rule starts as Pause. */
    fun add(packageName: String) = save(AppRule(packageName, AppMode.PAUSE))

    fun setMode(rule: AppRule, mode: AppMode) = save(rule.copy(mode = mode))

    fun setLimit(rule: AppRule, minutes: Int?) = save(rule.copy(dailyLimitMin = minutes))

    private fun save(rule: AppRule) {
        viewModelScope.launch { dao.upsert(rule) }
    }
}
