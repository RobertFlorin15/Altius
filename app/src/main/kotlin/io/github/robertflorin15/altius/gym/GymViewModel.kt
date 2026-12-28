package io.github.robertflorin15.altius.gym

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.PlannedDay
import io.github.robertflorin15.altius.core.data.PlannedExercise
import io.github.robertflorin15.altius.core.data.SessionExercise
import io.github.robertflorin15.altius.core.data.SetLog
import io.github.robertflorin15.altius.core.data.SetType
import io.github.robertflorin15.altius.core.data.TemplateExercise
import io.github.robertflorin15.altius.core.data.WorkoutSession
import io.github.robertflorin15.altius.core.data.WorkoutTemplate
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PlannedRow(val item: TemplateExercise, val exercise: Exercise)

data class DayPlan(val template: WorkoutTemplate, val rows: List<PlannedRow>)

data class RecentWorkout(val sessionId: Long, val name: String, val startedAt: Long, val sets: Int, val volume: Double)

data class GymState(
    val today: LocalDate,
    /** By day of week, 1 = Monday. */
    val days: Map<Int, DayPlan>,
    val library: List<Exercise>,
    val active: WorkoutSession?,
    val recent: List<RecentWorkout>,
)

private const val RECENT_DAYS = 30L
private const val RECENT_SHOWN = 5

/** The split and the recent workouts, for the Gym tab and the split editor. */
class GymViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = application.altius.database.gym()
    private val today = MutableStateFlow(LocalDate.now())

    /** A double tap must not start two workouts or fill a day twice. */
    private val writing = Mutex()

    private val split = combine(dao.observeTemplates(), dao.observeTemplateExercises()) { templates, rows ->
        templates to rows
    }

    private val history = dao.observeRecords(
        LocalDate.now().minusDays(RECENT_DAYS).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    )

    /** Null while loading. */
    val state = combine(today, dao.observeExercises(), split, dao.observeActiveSession(), history) {
            date, library, (templates, rows), active, records ->
        val byId = library.associateBy { it.id }
        GymState(
            today = date,
            days = templates.associate { template ->
                template.dayOfWeek to DayPlan(
                    template,
                    rows.filter { it.templateId == template.id }
                        .mapNotNull { item -> byId[item.exerciseId]?.let { PlannedRow(item, it) } },
                )
            },
            library = library,
            active = active,
            recent = records.filter { it.endedAt != null }
                .groupBy { it.sessionId }
                .map { (id, sets) ->
                    val working = sets.filter { it.type != SetType.WARMUP }
                    RecentWorkout(
                        sessionId = id,
                        name = sets.first().sessionName,
                        startedAt = sets.first().startedAt,
                        sets = working.size,
                        volume = volume(working.map { it.weight to it.reps }),
                    )
                }
                .sortedByDescending { it.startedAt }
                .take(RECENT_SHOWN),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { dao.seedExercises(EXERCISE_LIBRARY) }
    }

    fun refresh() {
        today.value = LocalDate.now()
    }

    /** Starts [day] with the sets of last time filled in. */
    fun start(day: DayPlan, onStarted: () -> Unit) {
        viewModelScope.launch {
            writing.withLock {
                if (dao.observeActiveSession().first() == null) startNow(day)
            }
            onStarted()
        }
    }

    private suspend fun startNow(day: DayPlan) {
        val records = dao.observeRecords(0).first()
        val plan = day.rows.mapIndexed { position, row ->
            PlannedExercise(
                SessionExercise(
                    sessionId = 0,
                    exerciseId = row.exercise.id,
                    position = position,
                    repMin = row.item.repMin,
                    repMax = row.item.repMax,
                ),
                plannedSets(lastSets(records, row.exercise.id), row.item.targetSets, row.item.repMin)
                    .mapIndexed { index, set ->
                        SetLog(
                            sessionExerciseId = 0,
                            position = index,
                            type = set.type,
                            weight = set.weight,
                            reps = set.reps,
                        )
                    },
            )
        }
        dao.startSession(WorkoutSession(name = day.template.name, startedAt = System.currentTimeMillis()), plan)
    }

    /** Push, pull and legs, for the days still free. */
    fun createSample() {
        viewModelScope.launch { writing.withLock { insertSample() } }
    }

    private suspend fun insertSample() {
        dao.seedExercises(EXERCISE_LIBRARY)
        val byName = dao.observeExercises().first().associateBy { it.name }
        val taken = dao.observeTemplates().first().map { it.dayOfWeek }.toSet()
        val days = SAMPLE_SPLIT.filterKeys { it !in taken }.map { (day, plan) ->
            val (name, exercises) = plan
            PlannedDay(
                WorkoutTemplate(name = name, dayOfWeek = day),
                exercises.mapNotNull { sample -> byName[sample.name]?.let { it to sample } }
                    .mapIndexed { position, (exercise, sample) ->
                        TemplateExercise(
                            templateId = 0,
                            exerciseId = exercise.id,
                            position = position,
                            targetSets = sample.sets,
                            repMin = sample.repMin,
                            repMax = sample.repMax,
                        )
                    },
            )
        }
        dao.insertSplit(days)
    }

    fun addDay(dayOfWeek: Int, name: String) {
        viewModelScope.launch {
            writing.withLock {
                if (dao.observeTemplates().first().none { it.dayOfWeek == dayOfWeek }) {
                    dao.insertTemplate(WorkoutTemplate(name = name, dayOfWeek = dayOfWeek))
                }
            }
        }
    }

    fun rename(template: WorkoutTemplate, name: String) {
        viewModelScope.launch { dao.updateTemplate(template.copy(name = name)) }
    }

    /** Makes the day a rest day. Past workouts stay. */
    fun removeDay(template: WorkoutTemplate) {
        viewModelScope.launch { dao.deleteTemplate(template) }
    }

    fun addExercise(day: DayPlan, exercise: Exercise) {
        viewModelScope.launch {
            dao.insertTemplateExercise(
                TemplateExercise(
                    templateId = day.template.id,
                    exerciseId = exercise.id,
                    position = (day.rows.maxOfOrNull { it.item.position } ?: -1) + 1,
                    targetSets = 3,
                    repMin = exercise.repMin,
                    repMax = exercise.repMax,
                ),
            )
        }
    }

    fun update(item: TemplateExercise) {
        viewModelScope.launch { dao.updateTemplateExercises(listOf(item)) }
    }

    fun remove(item: TemplateExercise) {
        viewModelScope.launch { dao.deleteTemplateExercise(item) }
    }

    /** Moves an exercise up (-1) or down (+1) within its day. */
    fun move(day: DayPlan, item: TemplateExercise, step: Int) {
        val items = day.rows.map { it.item }.toMutableList()
        val from = items.indexOfFirst { it.id == item.id }
        val to = from + step
        if (from < 0 || to !in items.indices) return
        items.add(to, items.removeAt(from))
        viewModelScope.launch {
            dao.updateTemplateExercises(items.mapIndexed { position, each -> each.copy(position = position) })
        }
    }

    fun createExercise(exercise: Exercise, then: (Exercise) -> Unit) {
        viewModelScope.launch { then(exercise.copy(id = dao.insertExercise(exercise))) }
    }
}
