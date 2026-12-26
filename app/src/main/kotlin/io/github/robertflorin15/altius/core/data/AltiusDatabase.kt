package io.github.robertflorin15.altius.core.data

import androidx.room3.AutoMigration
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.Upsert
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

@Dao
interface RuleDao {
    @Query("SELECT * FROM app_rules")
    fun observeAll(): Flow<List<AppRule>>

    @Upsert
    suspend fun upsert(rule: AppRule)
}

@Dao
interface AttemptDao {
    @Insert
    suspend fun insert(attempt: Attempt)

    @Query("SELECT COUNT(*) FROM attempts WHERE at >= :since")
    fun observeCountSince(since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM attempts WHERE at >= :since AND outcome = 'CLOSED'")
    fun observeClosedSince(since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM attempts WHERE packageName = :packageName AND at >= :since")
    suspend fun countFor(packageName: String, since: Long): Int
}

@Database(
    entities = [AppRule::class, Attempt::class],
    version = 2,
    // 2 adds AppRule.dailyLimitMin and Attempt.chosenMin.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AltiusDatabase : RoomDatabase() {
    abstract fun rules(): RuleDao
    abstract fun attempts(): AttemptDao
}

/** Local midnight, in epoch milliseconds. */
fun startOfToday(): Long =
    LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
