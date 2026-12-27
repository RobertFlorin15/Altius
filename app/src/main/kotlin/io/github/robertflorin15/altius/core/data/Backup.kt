package io.github.robertflorin15.altius.core.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val APP = "altius"

/** Raise when the meaning of a field changes, and keep reading the old ones. */
private const val FORMAT = 1

/** Every table, as written to a backup file. */
@Serializable
data class Backup(
    val app: String = APP,
    val format: Int = FORMAT,
    val rules: List<AppRule> = emptyList(),
    val attempts: List<Attempt> = emptyList(),
    val dailyUsage: List<DailyUsage> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val templates: List<WorkoutTemplate> = emptyList(),
    val templateExercises: List<TemplateExercise> = emptyList(),
    val sessions: List<WorkoutSession> = emptyList(),
    val sessionExercises: List<SessionExercise> = emptyList(),
    val sets: List<SetLog> = emptyList(),
    val flags: List<ExerciseFlag> = emptyList(),
)

private val json = Json { encodeDefaults = true }

fun encodeBackup(backup: Backup): String = json.encodeToString(Backup.serializer(), backup)

/** Throws if [text] is not an Altius backup this version can read. */
fun decodeBackup(text: String): Backup {
    val backup = json.decodeFromString(Backup.serializer(), text)
    require(backup.app == APP && backup.format == FORMAT) { "Not an Altius backup" }
    return backup
}

@Dao
interface BackupDao {
    @Query("SELECT * FROM app_rules") suspend fun rules(): List<AppRule>
    @Query("SELECT * FROM attempts") suspend fun attempts(): List<Attempt>
    @Query("SELECT * FROM daily_usage") suspend fun dailyUsage(): List<DailyUsage>
    @Query("SELECT * FROM exercises") suspend fun exercises(): List<Exercise>
    @Query("SELECT * FROM workout_templates") suspend fun templates(): List<WorkoutTemplate>
    @Query("SELECT * FROM template_exercises") suspend fun templateExercises(): List<TemplateExercise>
    @Query("SELECT * FROM workout_sessions") suspend fun sessions(): List<WorkoutSession>
    @Query("SELECT * FROM session_exercises") suspend fun sessionExercises(): List<SessionExercise>
    @Query("SELECT * FROM set_logs") suspend fun sets(): List<SetLog>
    @Query("SELECT * FROM exercise_flags") suspend fun flags(): List<ExerciseFlag>

    @Query("DELETE FROM app_rules") suspend fun clearRules()
    @Query("DELETE FROM attempts") suspend fun clearAttempts()
    @Query("DELETE FROM daily_usage") suspend fun clearDailyUsage()
    @Query("DELETE FROM exercise_flags") suspend fun clearFlags()
    @Query("DELETE FROM set_logs") suspend fun clearSets()
    @Query("DELETE FROM session_exercises") suspend fun clearSessionExercises()
    @Query("DELETE FROM workout_sessions") suspend fun clearSessions()
    @Query("DELETE FROM template_exercises") suspend fun clearTemplateExercises()
    @Query("DELETE FROM workout_templates") suspend fun clearTemplates()
    @Query("DELETE FROM exercises") suspend fun clearExercises()

    @Insert suspend fun insertRules(rows: List<AppRule>)
    @Insert suspend fun insertAttempts(rows: List<Attempt>)
    @Insert suspend fun insertDailyUsage(rows: List<DailyUsage>)
    @Insert suspend fun insertExercises(rows: List<Exercise>)
    @Insert suspend fun insertTemplates(rows: List<WorkoutTemplate>)
    @Insert suspend fun insertTemplateExercises(rows: List<TemplateExercise>)
    @Insert suspend fun insertSessions(rows: List<WorkoutSession>)
    @Insert suspend fun insertSessionExercises(rows: List<SessionExercise>)
    @Insert suspend fun insertSets(rows: List<SetLog>)
    @Insert suspend fun insertFlags(rows: List<ExerciseFlag>)

    @Transaction
    suspend fun read(): Backup = Backup(
        rules = rules(),
        attempts = attempts(),
        dailyUsage = dailyUsage(),
        exercises = exercises(),
        templates = templates(),
        templateExercises = templateExercises(),
        sessions = sessions(),
        sessionExercises = sessionExercises(),
        sets = sets(),
        flags = flags(),
    )

    /** All or nothing: a broken file leaves the data as it was. */
    @Transaction
    suspend fun replaceAll(backup: Backup) {
        // Children first when deleting, parents first when inserting.
        clearFlags()
        clearSets()
        clearSessionExercises()
        clearSessions()
        clearTemplateExercises()
        clearTemplates()
        clearExercises()
        clearRules()
        clearAttempts()
        clearDailyUsage()

        insertRules(backup.rules)
        insertAttempts(backup.attempts)
        insertDailyUsage(backup.dailyUsage)
        insertExercises(backup.exercises)
        insertTemplates(backup.templates)
        insertTemplateExercises(backup.templateExercises)
        insertSessions(backup.sessions)
        insertSessionExercises(backup.sessionExercises)
        insertSets(backup.sets)
        insertFlags(backup.flags)
    }
}
