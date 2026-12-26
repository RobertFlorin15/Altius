package io.github.robertflorin15.altius.rules

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.AppRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ManagedApp(val app: InstalledApp, val mode: AppMode)

/** [managed] have a rule; [available] can still be added. Null while loading. */
data class RulesState(val managed: List<ManagedApp>, val available: List<InstalledApp>)

class RulesViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = application.altius.database.rules()
    private val installed = MutableStateFlow<List<InstalledApp>?>(null)

    val state = combine(dao.observeAll(), installed) { rules, apps ->
        if (apps == null) return@combine null
        val modes = rules.associate { it.packageName to it.mode }
        RulesState(
            managed = apps.mapNotNull { app -> modes[app.packageName]?.let { ManagedApp(app, it) } },
            available = apps.filter { it.packageName !in modes },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Apps can be installed or removed while Altius is in the background. */
    fun refreshApps() {
        viewModelScope.launch {
            installed.value = withContext(Dispatchers.IO) { rulableApps(getApplication()) }
        }
    }

    fun setMode(packageName: String, mode: AppMode) {
        viewModelScope.launch { dao.upsert(AppRule(packageName, mode)) }
    }
}
