package io.github.robertflorin15.altius.core.data

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** What happens when an app is opened. */
enum class AppMode { ALLOW, PAUSE, BLOCK }

/** How a pause or block screen ended. */
enum class Outcome { CONTINUED, CLOSED }

@Entity(tableName = "app_rules")
data class AppRule(
    @PrimaryKey val packageName: String,
    val mode: AppMode,
    /** Minutes of use per day before the app is blocked. Null means no limit. */
    val dailyLimitMin: Int? = null,
)

/** One time a ruled app was opened and Altius stepped in. */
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
