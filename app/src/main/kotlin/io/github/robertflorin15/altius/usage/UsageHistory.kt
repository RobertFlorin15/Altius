package io.github.robertflorin15.altius.usage

import android.content.Context
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.DailyUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** How far back to ask. The system usually remembers less. */
private const val LOG_DAYS = 14

/** Saves the finished days the system still remembers, for the apps in Rules. */
suspend fun saveFinishedDays(context: Context) = withContext(Dispatchers.IO) {
    val database = context.altius.database
    val rules = database.rules().observeAll().first()
    if (rules.isEmpty()) return@withContext
    val days = UsageReader(context).finishedDays(LOG_DAYS) ?: return@withContext
    database.dailyUsage().insertNew(
        days.flatMap { (date, used) ->
            rules.map { DailyUsage(date.toEpochDay(), it.packageName, used[it.packageName] ?: 0, it.dailyLimitMin) }
        },
    )
}
