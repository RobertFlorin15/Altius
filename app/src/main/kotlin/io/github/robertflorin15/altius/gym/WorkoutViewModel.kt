package io.github.robertflorin15.altius.gym

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.ExerciseFlag
import io.github.robertflorin15.altius.core.data.FlagType
import io.github.robertflorin15.altius.core.data.PastFlag
import io.github.robertflorin15.altius.core.data.PlannedExercise
import io.github.robertflorin15.altius.core.data.SessionExercise
import io.github.robertflorin15.altius.core.data.SetLog
import io.github.robertflorin15.altius.core.data.SetRecord
import io.github.robertflorin15.altius.core.data.SetType
import io.github.robertflorin15.altius.core.data.WorkoutSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SetRow(val set: SetLog, val records: Set<Record>)

data class WorkoutExercise(
    val item: SessionExercise,
    val exercise: Exercise,
    val rows: List<SetRow>,
    /** Sets of this exercise in earlier workouts. */
    val past: List<SetRecord>,
    val last: List<SetRecord>,
    val suggestion: Suggestion?,
    val flags: Map<FlagType, ExerciseFlag>,
    /** Discomfort or form checks noted last time. */
    val warnings: List<PastFlag>,
    val swappedFrom: String?,
)

data class WorkoutState(val session: WorkoutSession, val exercises: List<WorkoutExercise>, val library: List<Exercise>)

/** Null while there is no workout in progress. */
data class Loaded(val workout: WorkoutState?)

/** The records of one exercise, shown when the workout is finished. */
data class ExerciseRecords(val name: String, val records: Set<Record>)

/** [lastSessions] is the latest finished workout of each exercise. */
private data class History(
    val records: List<SetRecord>,
    val flags: List<PastFlag>,
    val lastSessions: Map<Long, Long>,
)

private val CARRIED_OVER = setOf(FlagType.JOINT_DISCOMFORT, FlagType.FORM_CHECK)

/** The workout in progress. Every change is saved at once, so closing the app loses nothing. */
class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = application.altius.database.gym()

    /** Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state = dao.observeActiveSession()
        .distinctUntilChangedBy { it?.id }
        .flatMapLatest { session -> if (session == null) flowOf(Loaded(null)) else workout(session) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun workout(session: WorkoutSession): Flow<Loaded> = flow {
        // Earlier workouts do not change while this one goes on, so they are read once.
        val history = History(
            records = earlierRecords(session),
            flags = dao.pastFlags(),
            lastSessions = dao.pastExercises()
                .groupBy { it.exerciseId }
                .mapValues { (_, done) -> done.maxBy { it.startedAt }.sessionId },
        )
        emitAll(
            combine(
                dao.observeSessionExercises(session.id),
                dao.observeSessionSets(session.id),
                dao.observeSessionFlags(session.id),
                dao.observeExercises(),
            ) { items, sets, flags, library ->
                val byId = library.associateBy { it.id }
                val setsByItem = sets.groupBy { it.sessionExerciseId }
                val exercises = items.mapNotNull { item ->
                    val exercise = byId[item.exerciseId] ?: return@mapNotNull null
                    val mine = setsByItem[item.id].orEmpty()
                    val past = history.records.filter { it.exerciseId == exercise.id }
                    val last = lastSets(past, exercise.id)
                    WorkoutExercise(
                        item = item,
                        exercise = exercise,
                        rows = rows(mine, past),
                        past = past,
                        last = last,
                        suggestion = suggestion(last, item.repMax),
                        flags = flags.filter { it.sessionExerciseId == item.id }.associateBy { it.type },
                        warnings = history.flags.filter {
                            it.sessionId == history.lastSessions[exercise.id] &&
                                it.exerciseId == exercise.id &&
                                it.type in CARRIED_OVER
                        },
                        swappedFrom = item.swappedFromId?.let { byId[it]?.name },
                    )
                }
                Loaded(WorkoutState(session, exercises, library))
            },
        )
    }

    private fun rows(sets: List<SetLog>, past: List<SetRecord>): List<SetRow> {
        val earlier = mutableListOf<Pair<Double, Int>>()
        return sets.map { set ->
            if (!set.done || set.type == SetType.WARMUP) return@map SetRow(set, emptySet())
            val records = setRecords(set.weight, set.reps, past, earlier)
            earlier += set.weight to set.reps
            SetRow(set, records)
        }
    }

    private suspend fun earlierRecords(session: WorkoutSession) =
        dao.observeRecords(0).first().filter { it.sessionId != session.id }

    fun update(set: SetLog) {
        viewModelScope.launch { dao.updateSets(listOf(set)) }
    }

    /** Ticks a set. Later sets still without a weight take this one. */
    fun confirm(exercise: WorkoutExercise, set: SetLog) {
        val later = exercise.rows.map { it.set }
            .filter { !it.done && it.position > set.position && it.type == set.type && it.weight == 0.0 }
        val changed = listOf(set.copy(done = true)) + later.map { it.copy(weight = set.weight) }
        viewModelScope.launch { dao.updateSets(changed) }
    }

    fun addSet(exercise: WorkoutExercise) {
        val previous = exercise.rows.lastOrNull()?.set
        val set = SetLog(
            sessionExerciseId = exercise.item.id,
            position = (previous?.position ?: -1) + 1,
            type = previous?.type?.takeIf { it != SetType.WARMUP } ?: SetType.WORKING,
            weight = previous?.weight ?: 0.0,
            reps = previous?.reps ?: exercise.item.repMin,
        )
        viewModelScope.launch { dao.insertSets(listOf(set)) }
    }

    fun removeSet(set: SetLog) {
        viewModelScope.launch { dao.deleteSets(listOf(set)) }
    }

    /** Puts the suggested weight, or one more rep, on the working sets still to do. */
    fun applySuggestion(exercise: WorkoutExercise) {
        val suggestion = exercise.suggestion ?: return
        val pending = exercise.rows.map { it.set }.filter { !it.done && it.type == SetType.WORKING }
        val changed = pending.map { set ->
            when (suggestion) {
                is Suggestion.Weight -> set.copy(weight = suggestion.kg)
                Suggestion.Rep -> set.copy(reps = exercise.last.maxOf { it.reps } + 1)
            }
        }
        viewModelScope.launch { dao.updateSets(changed) }
    }

    /** Another exercise for this workout only. The split stays as it is. */
    fun swap(workout: WorkoutState, exercise: WorkoutExercise, replacement: Exercise) {
        if (replacement.id == exercise.item.exerciseId) return
        val item = exercise.item
        val (done, pending) = exercise.rows.map { it.set }.partition { it.done }
        val keep = done.isNotEmpty()
        val target = pending.count { it.type == SetType.WORKING }.coerceAtLeast(1)
        val moved = workout.exercises.map { it.item }
            .filter { it.position > item.position }
            .map { it.copy(position = it.position + 1) }
        viewModelScope.launch {
            val last = lastSets(earlierRecords(workout.session), replacement.id)
            val planned = PlannedExercise(
                SessionExercise(
                    sessionId = workout.session.id,
                    exerciseId = replacement.id,
                    position = if (keep) item.position + 1 else item.position,
                    repMin = replacement.repMin,
                    repMax = replacement.repMax,
                    // Swapping back to the planned exercise is no swap.
                    swappedFromId = (item.swappedFromId ?: item.exerciseId).takeIf { it != replacement.id },
                ),
                plannedSets(last, target, replacement.repMin).mapIndexed { index, set ->
                    SetLog(
                        sessionExerciseId = 0,
                        position = index,
                        type = set.type,
                        weight = set.weight,
                        reps = set.reps,
                    )
                },
            )
            dao.swap(item, keep, pending, moved, planned)
        }
    }

    fun toggleFlag(exercise: WorkoutExercise, type: FlagType, note: String) {
        viewModelScope.launch {
            val flag = exercise.flags[type]
            if (flag != null) dao.deleteFlag(flag) else dao.upsertFlag(ExerciseFlag(exercise.item.id, type, note))
        }
    }

    /** One note covers all the flags of an exercise. */
    fun noteFlags(exercise: WorkoutExercise, note: String) {
        viewModelScope.launch { exercise.flags.values.forEach { dao.upsertFlag(it.copy(note = note)) } }
    }

    fun setNotes(exercise: Exercise, notes: String) {
        viewModelScope.launch { dao.setNotes(exercise.id, notes) }
    }

    fun createExercise(exercise: Exercise, then: (Exercise) -> Unit) {
        viewModelScope.launch { then(exercise.copy(id = dao.insertExercise(exercise))) }
    }

    /** Saves the done sets and hands back the records beaten. */
    fun finish(workout: WorkoutState, onDone: (List<ExerciseRecords>) -> Unit) {
        val summary = workout.exercises
            .groupBy { it.exercise.id }
            .values
            .mapNotNull { same ->
                val done = same.flatMap { it.rows }.filter { it.set.done && it.set.type != SetType.WARMUP }
                if (done.isEmpty()) return@mapNotNull null
                val records = done.flatMap { it.records }.toMutableSet()
                if (isVolumeRecord(volume(done.map { it.set.weight to it.set.reps }), same.first().past)) {
                    records += Record.VOLUME
                }
                if (records.isEmpty()) null else ExerciseRecords(same.first().exercise.name, records.toSortedSet())
            }
        viewModelScope.launch {
            dao.finishSession(workout.session, System.currentTimeMillis())
            onDone(summary)
        }
    }

    fun discard(session: WorkoutSession) {
        viewModelScope.launch { dao.deleteSession(session) }
    }
}
