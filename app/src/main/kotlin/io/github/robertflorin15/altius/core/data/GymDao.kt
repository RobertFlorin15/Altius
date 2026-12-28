package io.github.robertflorin15.altius.core.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** A session exercise with its sets, before they have ids. */
data class PlannedExercise(val exercise: SessionExercise, val sets: List<SetLog>)

/** A day of the split with its exercises, before they have ids. */
data class PlannedDay(val template: WorkoutTemplate, val exercises: List<TemplateExercise>)

@Dao
interface GymDao {
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun exerciseCount(): Int

    @Insert
    suspend fun insertExercise(exercise: Exercise): Long

    @Query("UPDATE exercises SET notes = :notes WHERE id = :id")
    suspend fun setNotes(id: Long, notes: String)

    @Transaction
    suspend fun seedExercises(exercises: List<Exercise>) {
        if (exerciseCount() == 0) exercises.forEach { insertExercise(it) }
    }

    // The split.

    @Query("SELECT * FROM workout_templates ORDER BY dayOfWeek")
    fun observeTemplates(): Flow<List<WorkoutTemplate>>

    @Query("SELECT * FROM template_exercises ORDER BY position")
    fun observeTemplateExercises(): Flow<List<TemplateExercise>>

    @Insert
    suspend fun insertTemplate(template: WorkoutTemplate): Long

    @Update
    suspend fun updateTemplate(template: WorkoutTemplate)

    @Delete
    suspend fun deleteTemplate(template: WorkoutTemplate)

    @Insert
    suspend fun insertTemplateExercise(exercise: TemplateExercise)

    @Update
    suspend fun updateTemplateExercises(exercises: List<TemplateExercise>)

    @Delete
    suspend fun deleteTemplateExercise(exercise: TemplateExercise)

    @Transaction
    suspend fun insertSplit(days: List<PlannedDay>) {
        days.forEach { day ->
            val id = insertTemplate(day.template)
            day.exercises.forEach { insertTemplateExercise(it.copy(templateId = id)) }
        }
    }

    // Workouts.

    @Query("SELECT * FROM workout_sessions WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSession?>

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY position")
    fun observeSessionExercises(sessionId: Long): Flow<List<SessionExercise>>

    @Query(
        "SELECT l.* FROM set_logs l JOIN session_exercises e ON e.id = l.sessionExerciseId " +
            "WHERE e.sessionId = :sessionId ORDER BY l.position, l.id",
    )
    fun observeSessionSets(sessionId: Long): Flow<List<SetLog>>

    @Query(
        "SELECT f.* FROM exercise_flags f JOIN session_exercises e ON e.id = f.sessionExerciseId " +
            "WHERE e.sessionId = :sessionId",
    )
    fun observeSessionFlags(sessionId: Long): Flow<List<ExerciseFlag>>

    /** Done sets of workouts started since [since], oldest first. */
    @Query(
        "SELECT w.id AS sessionId, w.name AS sessionName, w.startedAt AS startedAt, w.endedAt AS endedAt, " +
            "e.exerciseId AS exerciseId, l.type AS type, l.weight AS weight, l.reps AS reps, l.rir AS rir " +
            "FROM set_logs l JOIN session_exercises e ON e.id = l.sessionExerciseId " +
            "JOIN workout_sessions w ON w.id = e.sessionId " +
            "WHERE l.done = 1 AND w.startedAt >= :since ORDER BY w.startedAt, e.position, l.position, l.id",
    )
    fun observeRecords(since: Long): Flow<List<SetRecord>>

    @Query(
        "SELECT e.sessionId AS sessionId, e.exerciseId AS exerciseId, f.type AS type, f.note AS note " +
            "FROM exercise_flags f JOIN session_exercises e ON e.id = f.sessionExerciseId " +
            "JOIN workout_sessions w ON w.id = e.sessionId WHERE w.endedAt IS NOT NULL",
    )
    suspend fun pastFlags(): List<PastFlag>

    @Query(
        "SELECT e.exerciseId AS exerciseId, e.sessionId AS sessionId, w.startedAt AS startedAt " +
            "FROM session_exercises e JOIN workout_sessions w ON w.id = e.sessionId WHERE w.endedAt IS NOT NULL",
    )
    suspend fun pastExercises(): List<PastExercise>

    @Insert
    suspend fun insertSession(session: WorkoutSession): Long

    @Update
    suspend fun updateSession(session: WorkoutSession)

    @Delete
    suspend fun deleteSession(session: WorkoutSession)

    @Insert
    suspend fun insertSessionExercise(exercise: SessionExercise): Long

    @Update
    suspend fun updateSessionExercises(exercises: List<SessionExercise>)

    @Delete
    suspend fun deleteSessionExercise(exercise: SessionExercise)

    @Insert
    suspend fun insertSets(sets: List<SetLog>)

    @Update
    suspend fun updateSets(sets: List<SetLog>)

    @Delete
    suspend fun deleteSets(sets: List<SetLog>)

    @Upsert
    suspend fun upsertFlag(flag: ExerciseFlag)

    @Delete
    suspend fun deleteFlag(flag: ExerciseFlag)

    @Query(
        "DELETE FROM set_logs WHERE done = 0 AND sessionExerciseId IN " +
            "(SELECT id FROM session_exercises WHERE sessionId = :sessionId)",
    )
    suspend fun deletePendingSets(sessionId: Long)

    /** A flagged exercise stays even without sets: it may hurt too much to do. */
    @Query(
        "DELETE FROM session_exercises WHERE sessionId = :sessionId AND " +
            "id NOT IN (SELECT sessionExerciseId FROM set_logs) AND " +
            "id NOT IN (SELECT sessionExerciseId FROM exercise_flags)",
    )
    suspend fun deleteEmptyExercises(sessionId: Long)

    @Query(
        "SELECT COUNT(*) FROM set_logs l JOIN session_exercises e ON e.id = l.sessionExerciseId " +
            "WHERE e.sessionId = :sessionId",
    )
    suspend fun setCount(sessionId: Long): Int

    @Transaction
    suspend fun startSession(session: WorkoutSession, plan: List<PlannedExercise>) {
        val sessionId = insertSession(session)
        plan.forEach { insertPlanned(it.copy(exercise = it.exercise.copy(sessionId = sessionId))) }
    }

    @Transaction
    suspend fun insertPlanned(planned: PlannedExercise) {
        val id = insertSessionExercise(planned.exercise)
        insertSets(planned.sets.map { it.copy(sessionExerciseId = id) })
    }

    /**
     * Another exercise for this workout only. [pending] are the sets not done yet:
     * they go, and [replacement] takes their place. [moved] are the exercises that
     * shift down when the old one stays because some of its sets are done.
     */
    @Transaction
    suspend fun swap(
        old: SessionExercise,
        keepOld: Boolean,
        pending: List<SetLog>,
        moved: List<SessionExercise>,
        replacement: PlannedExercise,
    ) {
        if (keepOld) {
            deleteSets(pending)
            updateSessionExercises(moved)
        } else {
            deleteSessionExercise(old)
        }
        insertPlanned(replacement)
    }

    /** Keeps only done sets. A workout without any is dropped. */
    @Transaction
    suspend fun finishSession(session: WorkoutSession, endedAt: Long) {
        deletePendingSets(session.id)
        deleteEmptyExercises(session.id)
        if (setCount(session.id) == 0) deleteSession(session) else updateSession(session.copy(endedAt = endedAt))
    }
}
