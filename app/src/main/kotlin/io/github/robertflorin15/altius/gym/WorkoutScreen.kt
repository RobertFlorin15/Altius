package io.github.robertflorin15.altius.gym

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.FlagType
import io.github.robertflorin15.altius.core.data.SetType
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.Chip
import io.github.robertflorin15.altius.core.design.PrimaryButton
import kotlinx.coroutines.delay

@StringRes
fun Record.label(): Int = when (this) {
    Record.WEIGHT -> R.string.record_weight
    Record.REPS -> R.string.record_reps
    Record.E1RM -> R.string.record_e1rm
    Record.VOLUME -> R.string.record_volume
}

@StringRes
private fun FlagType.label(): Int = when (this) {
    FlagType.JOINT_DISCOMFORT -> R.string.flag_discomfort
    FlagType.FORM_CHECK -> R.string.flag_form
    FlagType.FELT_EASY -> R.string.flag_easy
    FlagType.FELT_HARD -> R.string.flag_hard
}

/** Logs the workout in progress, one exercise at a time. */
@Composable
fun WorkoutScreen(onBack: () -> Unit) {
    val viewModel: WorkoutViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var index by rememberSaveable { mutableIntStateOf(-1) }
    var selected by rememberSaveable { mutableLongStateOf(0L) }
    var swapping by rememberSaveable { mutableStateOf(false) }
    var flagging by rememberSaveable { mutableStateOf(false) }
    var noting by rememberSaveable { mutableStateOf(false) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var discarding by rememberSaveable { mutableStateOf(false) }
    var summary by remember { mutableStateOf<List<ExerciseRecords>?>(null) }

    summary?.let { records ->
        Summary(records, onDone = onBack)
        return
    }
    val workout = state?.workout
    if (workout == null || workout.exercises.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            BackHeader(stringResource(R.string.gym_workout), onBack)
            if (workout != null) {
                Spacer(Modifier.weight(1f))
                PrimaryButton(stringResource(R.string.workout_discard), {
                    viewModel.discard(workout.session)
                    onBack()
                })
            }
        }
        return
    }

    // Opens on the first exercise with something left to do, then stays where the user is.
    val start = workout.exercises.indexOfFirst { exercise -> exercise.rows.any { !it.set.done } }.coerceAtLeast(0)
    val at = if (index in workout.exercises.indices) index else start
    LaunchedEffect(at) { index = at }
    val exercise = workout.exercises[at]
    val current = exercise.rows.firstOrNull { it.set.id == selected }
        ?: exercise.rows.firstOrNull { !it.set.done }
        ?: exercise.rows.lastOrNull()

    fun go(to: Int) {
        index = to
        selected = 0L
    }

    if (swapping) {
        fun swap(replacement: Exercise) {
            selected = 0L
            // A started exercise stays; show its replacement, right after it.
            val started = exercise.rows.any { it.set.done } && replacement.id != exercise.item.exerciseId
            index = if (started) at + 1 else at
            viewModel.swap(workout, exercise, replacement)
        }
        ExercisePicker(
            title = stringResource(R.string.workout_swap_title),
            library = workout.library,
            onPick = {
                swap(it)
                swapping = false
            },
            onCreate = { created ->
                viewModel.createExercise(created) { swap(it) }
                swapping = false
            },
            onBack = { swapping = false },
        )
        return
    }

    val pendingSets = workout.exercises.sumOf { each -> each.rows.count { !it.set.done } }
    val doneSets = workout.exercises.sumOf { each -> each.rows.count { it.set.done } }
    val finish = {
        finishing = false
        viewModel.finish(workout) { summary = it }
    }
    val askFinish = { if (pendingSets == 0 && doneSets > 0) finish() else finishing = true }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { go(at - 1) }, enabled = at > 0) { Text("‹", fontSize = 22.sp) }
            Text(
                stringResource(R.string.workout_position, at + 1, workout.exercises.size),
                color = AltiusColors.Muted,
            )
            TextButton(onClick = { go(at + 1) }, enabled = at < workout.exercises.lastIndex) {
                Text("›", fontSize = 22.sp)
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Elapsed(workout.session.name, workout.session.startedAt)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    exercise.exercise.name,
                    Modifier.weight(1f),
                    style = AltiusType.Heading,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                RoundButton("⇄", stringResource(R.string.workout_swap_title), { swapping = true })
                val flagged = exercise.flags.isNotEmpty()
                RoundButton(
                    "!",
                    stringResource(R.string.workout_flag_title),
                    { flagging = true },
                    color = if (flagged) AltiusColors.Alert else AltiusColors.Ink,
                    outline = if (flagged) AltiusColors.Alert else AltiusColors.Outline,
                )
            }
            exercise.swappedFrom?.let {
                Text(stringResource(R.string.workout_instead_of, it), color = AltiusColors.Muted, fontSize = 13.sp)
            }
            exercise.warnings.forEach { warning ->
                val name = stringResource(warning.type.label())
                Text(
                    if (warning.note.isBlank()) {
                        stringResource(R.string.workout_warning, name)
                    } else {
                        stringResource(R.string.workout_warning_note, name, warning.note)
                    },
                    Modifier.padding(top = 6.dp),
                    color = AltiusColors.Alert,
                    fontSize = 13.sp,
                )
            }
            val notes = exercise.exercise.notes
            Text(
                if (notes.isBlank()) stringResource(R.string.workout_add_note) else stringResource(R.string.workout_note, notes),
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.workout_edit_note)) { noting = true }
                    .padding(vertical = 8.dp),
                color = AltiusColors.Muted,
                fontSize = 13.sp,
            )
            LastTime(exercise, onSuggestion = { viewModel.applySuggestion(exercise) })
            Spacer(Modifier.height(12.dp))
            SetHeader()
            var number = 0
            exercise.rows.forEach { row ->
                if (row.set.type == SetType.WORKING) number++
                SetItem(
                    row = row,
                    number = number,
                    current = row.set.id == current?.set?.id,
                    onSelect = { selected = row.set.id },
                    onChange = { changed ->
                        if (changed.done && !row.set.done) {
                            // Ticking moves on to the next set.
                            selected = 0L
                            viewModel.confirm(exercise, changed)
                        } else {
                            selected = changed.id
                            viewModel.update(changed)
                        }
                    },
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { viewModel.addSet(exercise) }) { Text(stringResource(R.string.workout_add_set)) }
                current?.let { row ->
                    TextButton(onClick = { viewModel.removeSet(row.set) }) {
                        Text(stringResource(R.string.workout_remove_set))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        val pending = current?.takeIf { !it.set.done }
        val last = at == workout.exercises.lastIndex
        when {
            pending != null -> PrimaryButton(confirmLabel(exercise, pending), {
                selected = 0L
                viewModel.confirm(exercise, pending.set)
            })
            !last -> PrimaryButton(stringResource(R.string.workout_next), { go(at + 1) })
            else -> PrimaryButton(stringResource(R.string.workout_finish), askFinish)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = askFinish) { Text(stringResource(R.string.workout_finish)) }
            Spacer(Modifier.width(12.dp))
            TextButton(onClick = { discarding = true }) {
                Text(stringResource(R.string.workout_discard), color = AltiusColors.Muted)
            }
        }
    }

    if (flagging) FlagSheet(exercise, viewModel, onDismiss = { flagging = false })
    if (noting) {
        TextDialog(
            title = stringResource(R.string.workout_edit_note),
            initial = exercise.exercise.notes,
            confirm = stringResource(R.string.save),
            onDone = {
                viewModel.setNotes(exercise.exercise, it)
                noting = false
            },
            onDismiss = { noting = false },
        )
    }
    if (finishing) {
        ConfirmDialog(
            title = stringResource(R.string.workout_finish_title),
            body = stringResource(if (doneSets == 0) R.string.workout_finish_empty else R.string.workout_finish_body),
            confirm = stringResource(R.string.workout_finish),
            onConfirm = {
                if (doneSets == 0) {
                    finishing = false
                    viewModel.discard(workout.session)
                    onBack()
                } else {
                    finish()
                }
            },
            onDismiss = { finishing = false },
        )
    }
    if (discarding) {
        ConfirmDialog(
            title = stringResource(R.string.workout_discard_title),
            body = stringResource(R.string.workout_discard_body),
            confirm = stringResource(R.string.workout_discard),
            onConfirm = {
                discarding = false
                viewModel.discard(workout.session)
                onBack()
            },
            onDismiss = { discarding = false },
        )
    }
}

@Composable
private fun confirmLabel(exercise: WorkoutExercise, row: SetRow): String = when (row.set.type) {
    SetType.WARMUP -> stringResource(R.string.workout_confirm_warmup)
    SetType.DROPSET -> stringResource(R.string.workout_confirm_drop)
    SetType.WORKING -> stringResource(
        R.string.workout_confirm_set,
        exercise.rows.takeWhile { it.set.id != row.set.id }.count { it.set.type == SetType.WORKING } + 1,
    )
}

@Composable
private fun Elapsed(name: String, startedAt: Long) {
    val now by produceState(System.currentTimeMillis(), startedAt) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    SectionLabel(stringResource(R.string.workout_elapsed, name, ((now - startedAt) / 60_000).toInt()))
}

/** "Last: 80 kg × 8, 8, 8" and, when it is time to add, what to try. */
@Composable
private fun LastTime(exercise: WorkoutExercise, onSuggestion: () -> Unit) {
    val working = exercise.last.filter { it.type == SetType.WORKING }
    if (working.isEmpty()) {
        Text(stringResource(R.string.workout_first_time), color = AltiusColors.Muted, fontSize = 13.sp)
        return
    }
    // Sets at the same weight are listed together.
    val text = working.fold(mutableListOf<Pair<Double, MutableList<Int>>>()) { groups, set ->
        if (groups.lastOrNull()?.first == set.weight) {
            groups.last().second += set.reps
        } else {
            groups += set.weight to mutableListOf(set.reps)
        }
        groups
    }.map { (weight, reps) -> stringResource(R.string.workout_kg_reps, formatKg(weight), reps.joinToString()) }
        .joinToString("; ")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.workout_last, text), Modifier.weight(1f), color = AltiusColors.Muted, fontSize = 13.sp)
        exercise.suggestion?.let { suggestion ->
            Chip(
                text = when (suggestion) {
                    is Suggestion.Weight -> stringResource(R.string.workout_try_weight, formatKg(suggestion.kg))
                    Suggestion.Rep -> stringResource(R.string.workout_try_rep)
                },
                onClick = onSuggestion,
                modifier = Modifier.width(120.dp).height(40.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlagSheet(exercise: WorkoutExercise, viewModel: WorkoutViewModel, onDismiss: () -> Unit) {
    var note by rememberSaveable { mutableStateOf(exercise.flags.values.firstOrNull()?.note.orEmpty()) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AltiusColors.Surface,
        contentColor = AltiusColors.Ink,
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp)) {
            Text(stringResource(R.string.workout_flag_title), style = AltiusType.Title)
            Spacer(Modifier.height(16.dp))
            ChipGrid(
                choices = FlagType.entries,
                selected = { it in exercise.flags },
                label = { stringResource(it.label()) },
                onPick = { viewModel.toggleFlag(exercise, it, note.trim()) },
                columns = 2,
            )
            Spacer(Modifier.height(12.dp))
            TextField(
                value = note,
                // Saved as typed, so it is not lost if the app closes.
                onValueChange = {
                    note = it.take(120)
                    viewModel.noteFlags(exercise, note.trim())
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.flag_note)) },
                singleLine = true,
                colors = fieldColors(),
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.flag_hint), color = AltiusColors.Muted, fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Summary(records: List<ExerciseRecords>, onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = AltiusColors.Surface,
        title = { Text(stringResource(R.string.summary_title), style = AltiusType.Title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (records.isEmpty()) Text(stringResource(R.string.summary_no_records), style = AltiusType.Body)
                records.forEach { exercise ->
                    Text(
                        stringResource(
                            R.string.summary_line,
                            exercise.name,
                            exercise.records.map { stringResource(it.label()) }.joinToString(),
                        ),
                        style = AltiusType.Body,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.done)) } },
    )
}
