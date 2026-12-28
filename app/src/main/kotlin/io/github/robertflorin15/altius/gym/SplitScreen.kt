package io.github.robertflorin15.altius.gym

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.OutlineButton
import io.github.robertflorin15.altius.core.design.PrimaryButton
import java.time.LocalDate
import java.time.format.TextStyle

/** Edits what to train on each day of the week. */
@Composable
fun SplitScreen(onBack: () -> Unit) {
    val viewModel: GymViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var day by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    var expanded by rememberSaveable { mutableLongStateOf(0L) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var resting by rememberSaveable { mutableStateOf(false) }
    val current = state ?: return
    val plan = current.days[day]

    if (picking && plan != null) {
        ExercisePicker(
            title = stringResource(R.string.exercise_add_title),
            library = current.library,
            onPick = {
                viewModel.addExercise(plan, it)
                picking = false
            },
            onCreate = { exercise ->
                viewModel.createExercise(exercise) { viewModel.addExercise(plan, it) }
                picking = false
            },
            onBack = { picking = false },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.gym_split), onBack)
        Spacer(Modifier.height(8.dp))
        Days(selected = day, trained = current.days.keys, onSelect = { day = it })
        Spacer(Modifier.height(12.dp))

        if (plan == null) {
            Text(stringResource(R.string.split_rest, dayName(day)), style = AltiusType.Title)
            Spacer(Modifier.weight(1f))
            PrimaryButton(stringResource(R.string.split_add_workout), { naming = true })
            return@Column
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                plan.template.name,
                Modifier
                    .weight(1f)
                    .clickable(onClickLabel = stringResource(R.string.split_rename)) { naming = true }
                    .padding(vertical = 8.dp),
                style = AltiusType.Heading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = { resting = true }) { Text(stringResource(R.string.split_make_rest)) }
        }

        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(plan.rows, key = { _, row -> row.item.id }) { index, row ->
                val open = expanded == row.item.id
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (open) AltiusColors.Surface else Color.Transparent)
                        .padding(horizontal = if (open) 12.dp else 0.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = stringResource(R.string.split_edit)) {
                                expanded = if (open) 0L else row.item.id
                            }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(row.exercise.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(R.string.sets_by_reps, row.item.targetSets, row.item.repMin, row.item.repMax),
                            color = AltiusColors.Muted,
                        )
                    }
                    if (open) {
                        val item = row.item
                        Stepper(stringResource(R.string.split_sets), item.targetSets, 1..10) {
                            viewModel.update(item.copy(targetSets = it))
                        }
                        Stepper(stringResource(R.string.reps_from), item.repMin, 1..50) {
                            viewModel.update(item.copy(repMin = it, repMax = maxOf(item.repMax, it)))
                        }
                        Stepper(stringResource(R.string.reps_to), item.repMax, 1..50) {
                            viewModel.update(item.copy(repMax = it, repMin = minOf(item.repMin, it)))
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { viewModel.move(plan, item, -1) }, enabled = index > 0) {
                                Text(stringResource(R.string.split_up))
                            }
                            TextButton(onClick = { viewModel.move(plan, item, 1) }, enabled = index < plan.rows.lastIndex) {
                                Text(stringResource(R.string.split_down))
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { viewModel.remove(item) }) { Text(stringResource(R.string.remove)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlineButton(stringResource(R.string.split_add_exercise), { picking = true })
    }

    if (naming) {
        TextDialog(
            title = stringResource(if (plan == null) R.string.split_add_workout else R.string.split_rename),
            initial = plan?.template?.name.orEmpty(),
            confirm = stringResource(R.string.save),
            onDone = { name ->
                if (name.isNotEmpty()) {
                    if (plan == null) viewModel.addDay(day, name) else viewModel.rename(plan.template, name)
                }
                naming = false
            },
            onDismiss = { naming = false },
        )
    }
    if (resting && plan != null) {
        ConfirmDialog(
            title = stringResource(R.string.split_rest_title, plan.template.name),
            body = stringResource(R.string.split_rest_body),
            confirm = stringResource(R.string.split_make_rest),
            onConfirm = {
                viewModel.removeDay(plan.template)
                resting = false
            },
            onDismiss = { resting = false },
        )
    }
}

/** Monday to Sunday; a dot marks the training days. */
@Composable
private fun Days(selected: Int, trained: Set<Int>, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..7).forEach { day ->
            val isSelected = day == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) AltiusColors.Ink else AltiusColors.Surface)
                    .selectable(selected = isSelected, role = Role.Tab) { onSelect(day) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    dayName(day, TextStyle.SHORT).take(2),
                    color = if (isSelected) AltiusColors.Background else AltiusColors.Muted,
                    fontSize = 13.sp,
                )
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                day !in trained -> AltiusColors.Outline
                                isSelected -> AltiusColors.Background
                                else -> AltiusColors.Ink
                            },
                        ),
                )
            }
        }
    }
}
