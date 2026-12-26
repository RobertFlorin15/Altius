package io.github.robertflorin15.altius.blocker

import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.AppRule

/** Why the pause or block screen is shown. */
enum class StopReason { RULE, TIME_UP, LIMIT }

/** What the pause or block screen is about. */
data class Stop(
    val packageName: String,
    val mode: AppMode,
    val reason: StopReason,
    /** Minutes used today, when the app has a daily limit. */
    val usedMin: Int? = null,
    val limitMin: Int? = null,
)

/**
 * Milliseconds left before the daily limit. Zero or less means it is reached.
 * Null without a limit, or without usage data.
 */
fun AppRule.millisUntilLimit(usedMillis: Long?): Long? {
    val limit = dailyLimitMin ?: return null
    return usedMillis?.let { limit * 60_000L - it }
}

fun AppRule.isOverLimit(usedMillis: Long?): Boolean = millisUntilLimit(usedMillis)?.let { it <= 0 } == true
