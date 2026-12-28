package io.github.robertflorin15.altius.gym

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.Chip
import io.github.robertflorin15.altius.core.design.OutlineButton
import io.github.robertflorin15.altius.core.design.PrimaryButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SHORT_DATE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** Today's workout from the split, and what was done lately. */
@Composable
fun GymScreen(
    onOpenWorkout: () -> Unit,
    onEditSplit: () -> Unit,
    onRecovery: () -> Unit,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: GymViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var otherDay by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    val current = state ?: return
    val plan = current.days[current.today.dayOfWeek.value]
    val others = current.days.filter { (day, other) -> day != current.today.dayOfWeek.value && other.rows.isNotEmpty() }

    Column(modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            SectionLabel(stringResource(R.string.gym_today, dayName(current.today.dayOfWeek.value)))
            when {
                current.days.isEmpty() -> Setup(onSample = viewModel::createSample, onOwn = onEditSplit)
                plan == null -> Text(stringResource(R.string.gym_rest), style = AltiusType.Display)
                else -> Today(plan)
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.gym_recovery), onRecovery, Modifier.weight(1f))
                Chip(stringResource(R.string.gym_split), onEditSplit, Modifier.weight(1f))
                Chip(stringResource(R.string.gym_backup), onBackup, Modifier.weight(1f))
            }

            if (current.recent.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel(stringResource(R.string.gym_recent))
                current.recent.forEach { Recent(it) }
            }
        }

        if (current.active == null && others.isNotEmpty()) {
            TextButton(onClick = { otherDay = true }, Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.gym_other_day))
            }
        }
        when {
            current.active != null -> PrimaryButton(stringResource(R.string.gym_resume, current.active.name), onOpenWorkout)
            plan != null && plan.rows.isNotEmpty() ->
                PrimaryButton(stringResource(R.string.gym_start), { viewModel.start(plan, onOpenWorkout) })
        }
    }

    if (otherDay) {
        AlertDialog(
            onDismissRequest = { otherDay = false },
            containerColor = AltiusColors.Surface,
            title = { Text(stringResource(R.string.gym_other_day), style = AltiusType.Title) },
            text = {
                Column {
                    others.toSortedMap().forEach { (day, other) ->
                        Text(
                            stringResource(R.string.gym_day_choice, other.template.name, dayName(day)),
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    otherDay = false
                                    viewModel.start(other, onOpenWorkout)
                                }
                                .padding(vertical = 14.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { otherDay = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Today(plan: DayPlan) {
    Text(plan.template.name, style = AltiusType.Display, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(
        stringResource(
            R.string.gym_summary,
            pluralStringResource(R.plurals.exercises, plan.rows.size, plan.rows.size),
            pluralStringResource(R.plurals.sets, plan.rows.sumOf { it.item.targetSets }, plan.rows.sumOf { it.item.targetSets }),
        ),
        color = AltiusColors.Muted,
    )
    if (plan.rows.isEmpty()) return
    Spacer(Modifier.height(10.dp))
    Card {
        plan.rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.exercise.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.sets_by_reps, row.item.targetSets, row.item.repMin, row.item.repMax),
                    color = AltiusColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun Setup(onSample: () -> Unit, onOwn: () -> Unit) {
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.gym_setup_title), style = AltiusType.Heading)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.gym_setup_body), color = AltiusColors.Muted)
    Spacer(Modifier.height(20.dp))
    PrimaryButton(stringResource(R.string.gym_setup_sample), onSample)
    Spacer(Modifier.height(10.dp))
    OutlineButton(stringResource(R.string.gym_setup_own), onOwn)
}

@Composable
private fun Recent(workout: RecentWorkout) {
    val date = Instant.ofEpochMilli(workout.startedAt).atZone(ZoneId.systemDefault()).format(SHORT_DATE)
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(workout.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(date, color = AltiusColors.Muted, fontSize = 12.sp)
        }
        Text(
            stringResource(
                R.string.gym_recent_totals,
                pluralStringResource(R.plurals.sets, workout.sets, workout.sets),
                formatKg(workout.volume),
            ),
            color = AltiusColors.Muted,
            textAlign = TextAlign.End,
        )
    }
}
