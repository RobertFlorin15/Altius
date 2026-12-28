package io.github.robertflorin15.altius.gym

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.MuscleGroup
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Long enough for any muscle, which recovers within three days. */
private const val HISTORY_DAYS = 21L
private const val DAYS_BACK = -14
private const val DAYS_AHEAD = 3

private val DATE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** The muscles on the day [offset] days from today. */
data class RecoveryState(
    val offset: Int,
    val date: LocalDate,
    /** The workouts done that day. */
    val workouts: List<String>,
    val muscles: Map<MuscleGroup, MuscleState>,
)

private data class Day(val today: LocalDate, val now: Long, val offset: Int)

class RecoveryViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = application.altius.database.gym()
    private val zone = ZoneId.systemDefault()
    private val day = MutableStateFlow(Day(LocalDate.now(), System.currentTimeMillis(), 0))

    /** Null while loading. */
    val state = combine(
        day,
        dao.observeExercises(),
        dao.observeRecords(
            LocalDate.now().minusDays(HISTORY_DAYS).atStartOfDay(zone).toInstant().toEpochMilli(),
        ),
    ) { (today, now, offset), exercises, records ->
        val date = today.plusDays(offset.toLong())
        // A past day is shown as it ended; a coming day at this time of day.
        val at = when {
            offset < 0 -> date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            else -> Instant.ofEpochMilli(now).atZone(zone).plusDays(offset.toLong()).toInstant().toEpochMilli()
        }
        RecoveryState(
            offset = offset,
            date = date,
            workouts = records.filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == date }
                .map { it.sessionName }
                .distinct(),
            muscles = recovery(records, exercises.associateBy { it.id }, at),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun refresh() {
        day.update { Day(LocalDate.now(), System.currentTimeMillis(), 0) }
    }

    fun move(step: Int) {
        day.update { it.copy(offset = (it.offset + step).coerceIn(DAYS_BACK, DAYS_AHEAD)) }
    }
}

@StringRes
private fun Region.label(): Int = when (this) {
    Region.CHEST -> R.string.muscle_chest
    Region.BACK -> R.string.muscle_back
    Region.SHOULDERS -> R.string.muscle_shoulders
    Region.BICEPS -> R.string.muscle_biceps
    Region.TRICEPS -> R.string.muscle_triceps
    Region.FOREARMS -> R.string.muscle_forearms
    Region.CORE -> R.string.region_core
    Region.LEGS -> R.string.region_legs
}

private fun Freshness.color(): Color = when (this) {
    Freshness.WORKED -> AltiusColors.Ink
    Freshness.RECOVERING -> AltiusColors.Muted
    Freshness.READY -> Color(0xFF474744)
}

private val NotMuscle = Color(0xFF232321)

/** Which muscles are fresh and which still need rest, as a body in dots. */
@Composable
fun RecoveryScreen(onBack: () -> Unit) {
    val viewModel: RecoveryViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.gym_recovery), onBack)
        val current = state ?: return@Column
        DayPicker(current, onMove = viewModel::move)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(headline(current.muscles), style = AltiusType.Heading)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Figure(Body.front, current.muscles, stringResource(R.string.recovery_front_body), Modifier.weight(1f))
                Figure(Body.back, current.muscles, stringResource(R.string.recovery_back_body), Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf(R.string.recovery_front, R.string.recovery_back).forEach {
                    Text(
                        stringResource(it).uppercase(),
                        Modifier.weight(1f),
                        style = AltiusType.Label,
                        color = AltiusColors.Muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Legend()
            Spacer(Modifier.height(16.dp))
            Table(current)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.recovery_note), color = AltiusColors.Muted, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DayPicker(state: RecoveryState, onMove: (Int) -> Unit) {
    val name = when (state.offset) {
        0 -> stringResource(R.string.recovery_today)
        -1 -> stringResource(R.string.recovery_yesterday)
        1 -> stringResource(R.string.recovery_tomorrow)
        else -> state.date.format(DATE)
    }
    val label = if (state.workouts.isEmpty()) {
        name
    } else {
        stringResource(R.string.recovery_after, name, state.workouts.joinToString())
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onMove(-1) }, enabled = state.offset > DAYS_BACK) { Text("‹", fontSize = 22.sp) }
        Text(label, Modifier.weight(1f), textAlign = TextAlign.Center)
        TextButton(onClick = { onMove(1) }, enabled = state.offset < DAYS_AHEAD) { Text("›", fontSize = 22.sp) }
    }
}

/** "Ready: Legs, Chest", from the big muscle groups. */
@Composable
private fun headline(muscles: Map<MuscleGroup, MuscleState>): String {
    if (Region.entries.all { muscles.region(it).freshness == Freshness.READY }) {
        return stringResource(R.string.recovery_all)
    }
    val ready = listOf(Region.LEGS, Region.BACK, Region.CHEST, Region.SHOULDERS)
        .filter { muscles.region(it).freshness == Freshness.READY }
        .map { stringResource(it.label()) }
    return if (ready.isEmpty()) {
        stringResource(R.string.recovery_none)
    } else {
        stringResource(R.string.recovery_ready, ready.joinToString())
    }
}

@Composable
private fun Figure(
    dots: List<BodyDot>,
    muscles: Map<MuscleGroup, MuscleState>,
    description: String,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(
            Modifier
                .widthIn(max = 180.dp)
                .fillMaxWidth()
                .aspectRatio(Body.WIDTH / Body.HEIGHT)
                .semantics { contentDescription = description },
        ) {
            val scale = size.width / Body.WIDTH
            dots.forEach { dot ->
                val color = dot.muscle?.let { (muscles[it] ?: MuscleState()).freshness.color() } ?: NotMuscle
                drawCircle(color, Body.DOT_RADIUS * scale, Offset(dot.x * scale, dot.y * scale))
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(color))
}

@Composable
private fun Legend() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        listOf(
            Freshness.WORKED to R.string.recovery_worked,
            Freshness.RECOVERING to R.string.recovery_recovering,
            Freshness.READY to R.string.recovery_ready_label,
        ).forEach { (freshness, label) ->
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(freshness.color())
                Spacer(Modifier.width(6.dp))
                Text(stringResource(label), color = AltiusColors.Muted, fontSize = 12.sp)
            }
        }
    }
}

/** The regions, most tired first, with how rested they are and when they will be. */
@Composable
private fun Table(state: RecoveryState) {
    val zone = ZoneId.systemDefault()
    Row(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.recovery_muscle), Modifier.weight(1f))
        SectionLabel(stringResource(R.string.recovery_rested), Modifier.width(80.dp))
        SectionLabel(stringResource(R.string.recovery_ready_label), Modifier.width(56.dp))
    }
    Region.entries
        .map { it to state.muscles.region(it) }
        .sortedBy { (_, muscle) -> muscle.rested }
        .forEach { (region, muscle) ->
            val readyAt = muscle.readyAt
            val ready = if (readyAt == null) {
                stringResource(R.string.recovery_now)
            } else {
                val date = Instant.ofEpochMilli(readyAt).atZone(zone).toLocalDate()
                if (date == state.date) {
                    stringResource(R.string.recovery_later)
                } else {
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(muscle.freshness.color())
                Spacer(Modifier.width(8.dp))
                Text(stringResource(region.label()), Modifier.weight(1f))
                Text(
                    stringResource(R.string.recovery_percent, (muscle.rested * 100).toInt()),
                    Modifier.width(80.dp),
                    color = AltiusColors.Muted,
                )
                Text(ready, Modifier.width(56.dp), color = AltiusColors.Muted)
            }
        }
}
