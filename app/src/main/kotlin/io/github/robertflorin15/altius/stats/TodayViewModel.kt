package io.github.robertflorin15.altius.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.startOfToday
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class TodayState(val opens: Int = 0, val closed: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = application.altius.database.attempts()
    private val since = MutableStateFlow(startOfToday())

    val state = since.flatMapLatest { start ->
        combine(dao.observeCountSince(start), dao.observeClosedSince(start), ::TodayState)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    /** The day may have changed since the screen was last shown. */
    fun refresh() {
        since.value = startOfToday()
    }
}
