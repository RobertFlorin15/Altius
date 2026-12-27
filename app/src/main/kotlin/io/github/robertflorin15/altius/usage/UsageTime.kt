package io.github.robertflorin15.altius.usage

import java.time.LocalDate
import java.time.ZoneId

/** The parts of a system usage event that time counting needs. */
data class UsageEvent(val type: Type, val time: Long, val packageName: String, val className: String) {
    enum class Type { RESUMED, PAUSED, STOPPED, SCREEN_OFF }
}

/**
 * Time each app spent in front between [from] and [to], in milliseconds.
 * [events] are in order. An app is in front while it has a resumed screen and the
 * screen is on. A first "paused" event means it was already in front at [from].
 */
fun foregroundMillis(events: Sequence<UsageEvent>, from: Long, to: Long): Map<String, Long> {
    val total = HashMap<String, Long>()
    val frontSince = HashMap<String, Long>()
    val resumed = HashMap<String, HashSet<String>>()
    val seen = HashSet<String>()

    fun leave(packageName: String, at: Long) {
        val since = frontSince.remove(packageName) ?: return
        total[packageName] = (total[packageName] ?: 0) + (at - since)
    }

    for (event in events) {
        val pkg = event.packageName
        when (event.type) {
            UsageEvent.Type.RESUMED -> {
                seen += pkg
                resumed.getOrPut(pkg) { HashSet() }.add(event.className)
                if (pkg !in frontSince) frontSince[pkg] = event.time
            }

            UsageEvent.Type.PAUSED, UsageEvent.Type.STOPPED -> {
                if (event.type == UsageEvent.Type.PAUSED && seen.add(pkg)) frontSince[pkg] = from
                val screens = resumed[pkg]
                screens?.remove(event.className)
                if (screens.isNullOrEmpty()) leave(pkg, event.time)
            }

            UsageEvent.Type.SCREEN_OFF -> {
                frontSince.keys.toList().forEach { leave(it, event.time) }
                resumed.clear()
            }
        }
    }
    frontSince.keys.toList().forEach { leave(it, to) }
    return total
}

/**
 * [foregroundMillis] for each of [days] that the log covers from its start.
 * Android keeps events for a few days only. [events] are in order.
 */
fun usagePerDay(
    events: List<UsageEvent>,
    days: List<LocalDate>,
    zone: ZoneId,
): Map<LocalDate, Map<String, Long>> {
    val logStart = events.firstOrNull()?.time ?: return emptyMap()
    fun startOf(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    return days.filter { startOf(it) >= logStart }.associateWith { day ->
        val from = startOf(day)
        val to = startOf(day.plusDays(1))
        foregroundMillis(events.asSequence().filter { it.time in from until to }, from, to)
    }
}
