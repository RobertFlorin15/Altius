package io.github.robertflorin15.altius.core.data

import androidx.room3.AutoMigration
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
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

@Dao
interface DailyUsageDao {
    /** A finished day does not change, so saved rows stay as they are. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(rows: List<DailyUsage>)

    @Query("SELECT * FROM daily_usage WHERE date >= :since")
    fun observeSince(since: Long): Flow<List<DailyUsage>>
}

@Database(
    entities = [
        AppRule::class, Attempt::class, DailyUsage::class,
        Exercise::class, WorkoutTemplate::class, TemplateExercise::class,
        WorkoutSession::class, SessionExercise::class, SetLog::class, ExerciseFlag::class,
    ],
    version = 4,
    // 2 adds AppRule.dailyLimitMin and Attempt.chosenMin. 3 adds DailyUsage. 4 adds the gym tables.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class AltiusDatabase : RoomDatabase() {
    abstract fun rules(): RuleDao
    abstract fun attempts(): AttemptDao
    abstract fun dailyUsage(): DailyUsageDao
    abstract fun gym(): GymDao
    abstract fun backup(): BackupDao
}

/** Local midnight, in epoch milliseconds. */
fun startOfToday(): Long =
    LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
