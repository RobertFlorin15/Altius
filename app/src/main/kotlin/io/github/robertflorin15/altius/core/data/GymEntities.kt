package io.github.robertflorin15.altius.core.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class MuscleGroup {
    CHEST, BACK, LOWER_BACK, SHOULDERS, BICEPS, TRICEPS, FOREARMS, ABS, GLUTES, QUADS, HAMSTRINGS, CALVES
}

@Serializable
enum class Equipment { BARBELL, DUMBBELL, MACHINE, CABLE, BODYWEIGHT, OTHER }

@Serializable
enum class SetType { WARMUP, WORKING, DROPSET }

@Serializable
enum class FlagType { JOINT_DISCOMFORT, FORM_CHECK, FELT_EASY, FELT_HARD }

@Serializable
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val primaryMuscle: MuscleGroup,
    /** [MuscleGroup] names separated by commas. */
    val secondaryMuscles: String = "",
    val equipment: Equipment,
    /** Shown on every workout, such as the seat height. */
    val notes: String = "",
    /** Rep range offered when the exercise is added to a day. */
    val repMin: Int = 8,
    val repMax: Int = 12,
) {
    fun secondary(): List<MuscleGroup> =
        secondaryMuscles.split(',').mapNotNull { name -> MuscleGroup.entries.firstOrNull { it.name == name } }
}

/** What to train on one day of the week. */
@Serializable
@Entity(tableName = "workout_templates", indices = [Index(value = ["dayOfWeek"], unique = true)])
data class WorkoutTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 1 is Monday, 7 is Sunday. */
    val dayOfWeek: Int,
)

@Serializable
@Entity(
    tableName = "template_exercises",
    indices = [Index("templateId"), Index("exerciseId")],
    foreignKeys = [
        ForeignKey(WorkoutTemplate::class, ["id"], ["templateId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exerciseId"]),
    ],
)
data class TemplateExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val exerciseId: Long,
    val position: Int,
    val targetSets: Int,
    val repMin: Int,
    val repMax: Int,
)

/** One workout. It keeps its own exercises, so editing the split leaves history alone. */
@Serializable
@Entity(tableName = "workout_sessions", indices = [Index("startedAt")])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Copied from the day, such as "Push". */
    val name: String,
    /** Epoch milliseconds. */
    val startedAt: Long,
    /** Null while the workout is in progress. */
    val endedAt: Long? = null,
)

@Serializable
@Entity(
    tableName = "session_exercises",
    indices = [Index("sessionId"), Index("exerciseId")],
    foreignKeys = [
        ForeignKey(WorkoutSession::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exerciseId"]),
    ],
)
data class SessionExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val position: Int,
    val repMin: Int,
    val repMax: Int,
    /** The planned exercise, when another one was swapped in for this workout. */
    val swappedFromId: Long? = null,
)

@Serializable
@Entity(
    tableName = "set_logs",
    indices = [Index("sessionExerciseId")],
    foreignKeys = [ForeignKey(SessionExercise::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE)],
)
data class SetLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionExerciseId: Long,
    val position: Int,
    val type: SetType,
    /** Kilograms; 0 for bodyweight. */
    val weight: Double,
    val reps: Int,
    /** Reps left in reserve. Null when not noted. */
    val rir: Int? = null,
    val done: Boolean = false,
)

@Serializable
@Entity(
    tableName = "exercise_flags",
    primaryKeys = ["sessionExerciseId", "type"],
    foreignKeys = [ForeignKey(SessionExercise::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE)],
)
data class ExerciseFlag(
    val sessionExerciseId: Long,
    val type: FlagType,
    val note: String = "",
)

/** A done set with the workout it belongs to. */
data class SetRecord(
    val sessionId: Long,
    val sessionName: String,
    val startedAt: Long,
    val endedAt: Long?,
    val exerciseId: Long,
    val type: SetType,
    val weight: Double,
    val reps: Int,
    val rir: Int?,
)

/** An exercise of a finished workout, done or only flagged. */
data class PastExercise(
    val exerciseId: Long,
    val sessionId: Long,
    val startedAt: Long,
)

/** A flag from a finished workout. */
data class PastFlag(
    val sessionId: Long,
    val exerciseId: Long,
    val type: FlagType,
    val note: String,
)
