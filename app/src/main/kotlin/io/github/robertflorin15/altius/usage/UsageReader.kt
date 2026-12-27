package io.github.robertflorin15.altius.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import io.github.robertflorin15.altius.core.data.startOfToday
import java.time.LocalDate
import java.time.ZoneId

/** Reads time per app from the system. Needs "Usage access". */
class UsageReader(private val context: Context) {
    private val manager = context.getSystemService(UsageStatsManager::class.java)

    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Milliseconds in front today, per package. Null without access. */
    fun usedToday(): Map<String, Long>? {
        if (!hasAccess()) return null
        val from = startOfToday()
        val to = System.currentTimeMillis()
        return foregroundMillis(read(manager.queryEvents(from, to)), from, to)
    }

    /** Time per app for the last [count] days before today. Null without access. */
    fun finishedDays(count: Int): Map<LocalDate, Map<String, Long>>? {
        if (!hasAccess()) return null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val days = (count downTo 1).map { today.minusDays(it.toLong()) }
        // One day more, to see whether the log covers the oldest day from its start.
        val from = days.first().minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = read(manager.queryEvents(from, startOfToday())).toList()
        return usagePerDay(events, days, zone)
    }

    private fun read(events: UsageEvents): Sequence<UsageEvent> = sequence {
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            val type = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEvent.Type.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEvent.Type.PAUSED
                UsageEvents.Event.ACTIVITY_STOPPED -> UsageEvent.Type.STOPPED
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN ->
                    UsageEvent.Type.SCREEN_OFF
                else -> continue
            }
            yield(UsageEvent(type, event.timeStamp, event.packageName.orEmpty(), event.className.orEmpty()))
        }
    }
}
