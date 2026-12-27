package io.github.robertflorin15.altius.core.data

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable

/** What happens when an app is opened. */
@Serializable
enum class AppMode { ALLOW, PAUSE, BLOCK }

/** How a pause or block screen ended. */
@Serializable
enum class Outcome { CONTINUED, CLOSED }

@Serializable
@Entity(tableName = "app_rules")
data class AppRule(
    @PrimaryKey val packageName: String,
    val mode: AppMode,
    /** Minutes of use per day before the app is blocked. Null means no limit. */
    val dailyLimitMin: Int? = null,
)

/** One time a ruled app was opened and Altius stepped in. */
@Serializable
@Entity(tableName = "attempts", indices = [Index("at"), Index("packageName")])
data class Attempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    /** Epoch milliseconds. */
    val at: Long,
    val mode: AppMode,
    val outcome: Outcome,
    /** Minutes picked on "How long?" when the user continued. */
    val chosenMin: Int? = null,
)

/** Time one app in Rules was on screen on a finished day. */
@Serializable
@Entity(tableName = "daily_usage", primaryKeys = ["date", "packageName"])
data class DailyUsage(
    /** Days since 1970-01-01, local time. */
    val date: Long,
    val packageName: String,
    val millis: Long,
    /** The daily limit when the day was saved. */
    val limitMin: Int?,
)
