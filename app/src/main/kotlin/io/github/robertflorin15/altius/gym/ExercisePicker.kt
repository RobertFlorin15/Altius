package io.github.robertflorin15.altius.gym

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.Equipment
import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.MuscleGroup
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.PrimaryButton

/** Search the exercises, or create one. */
@Composable
fun ExercisePicker(
    title: String,
    library: List<Exercise>,
    onPick: (Exercise) -> Unit,
    onCreate: (Exercise) -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var creating by rememberSaveable { mutableStateOf(false) }

    BackHandler { if (creating) creating = false else onBack() }
    if (creating) {
        NewExercise(initialName = query.trim(), onSave = onCreate, onBack = { creating = false })
        return
    }

    val muscles = MuscleGroup.entries.associateWith { stringResource(it.label()) }
    val equipment = Equipment.entries.associateWith { stringResource(it.label()) }
    val shown = library.filter { exercise ->
        val search = query.trim()
        exercise.name.contains(search, ignoreCase = true) ||
            muscles.getValue(exercise.primaryMuscle).contains(search, ignoreCase = true)
    }

    Column(Modifier.fillMaxSize()) {
        BackHeader(title, onBack)
        Spacer(Modifier.height(8.dp))
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.exercise_search)) },
            singleLine = true,
            colors = fieldColors(),
        )
        TextButton(onClick = { creating = true }) { Text(stringResource(R.string.exercise_new)) }
        LazyColumn(Modifier.weight(1f)) {
            items(shown, key = { it.id }) { exercise ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(exercise) }
                        .padding(vertical = 10.dp),
                ) {
                    Text(exercise.name)
                    Text(
                        stringResource(
                            R.string.exercise_detail,
                            muscles.getValue(exercise.primaryMuscle),
                            equipment.getValue(exercise.equipment),
                        ),
                        color = AltiusColors.Muted,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun NewExercise(initialName: String, onSave: (Exercise) -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var primary by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    // Comma-separated names, as stored.
    var secondary by rememberSaveable { mutableStateOf("") }
    var equipment by rememberSaveable { mutableStateOf(Equipment.MACHINE) }
    var repMin by rememberSaveable { mutableIntStateOf(8) }
    var repMax by rememberSaveable { mutableIntStateOf(12) }
    val helpers = secondary.split(',').filter { it.isNotEmpty() }

    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.exercise_new_title), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            TextField(
                value = name,
                onValueChange = { name = it.take(60) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.exercise_name)) },
                singleLine = true,
                colors = fieldColors(),
            )
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.exercise_main_muscle))
            Spacer(Modifier.height(8.dp))
            ChipGrid(MuscleGroup.entries, { it == primary }, { stringResource(it.label()) }, { primary = it })
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.exercise_helper_muscles))
            Spacer(Modifier.height(8.dp))
            ChipGrid(
                MuscleGroup.entries.filter { it != primary },
                { it.name in helpers },
                { stringResource(it.label()) },
                { muscle ->
                    val next = if (muscle.name in helpers) helpers - muscle.name else helpers + muscle.name
                    secondary = next.joinToString(",")
                },
            )
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.exercise_equipment))
            Spacer(Modifier.height(8.dp))
            ChipGrid(Equipment.entries, { it == equipment }, { stringResource(it.label()) }, { equipment = it })
            Spacer(Modifier.height(16.dp))
            Stepper(stringResource(R.string.reps_from), repMin, 1..50) {
                repMin = it
                repMax = maxOf(repMax, it)
            }
            Stepper(stringResource(R.string.reps_to), repMax, 1..50) {
                repMax = it
                repMin = minOf(repMin, it)
            }
        }
        Spacer(Modifier.height(12.dp))
        val muscle = primary
        if (name.isNotBlank() && muscle != null) {
            PrimaryButton(stringResource(R.string.save), {
                onSave(
                    Exercise(
                        name = name.trim(),
                        primaryMuscle = muscle,
                        secondaryMuscles = helpers.filter { it != muscle.name }.joinToString(","),
                        equipment = equipment,
                        repMin = repMin,
                        repMax = repMax,
                    ),
                )
            })
        } else {
            Text(stringResource(R.string.exercise_needs), color = AltiusColors.Muted)
        }
    }
}
