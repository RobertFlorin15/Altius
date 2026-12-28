package io.github.robertflorin15.altius.gym

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.SetLog
import io.github.robertflorin15.altius.core.data.SetType
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.Chip
import kotlinx.coroutines.delay

private val CurrentRow = Color(0xFF1C1C1A)
private val LABEL_WIDTH = 44.dp
private val TICK_WIDTH = 44.dp
private val STEP_HEIGHT = 44.dp

@Composable
fun SetHeader() {
    Row(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.set_header), Modifier.width(LABEL_WIDTH))
        Text(
            stringResource(R.string.kg_header).uppercase(),
            Modifier.weight(1f),
            style = AltiusType.Label,
            color = AltiusColors.Muted,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.reps_header).uppercase(),
            Modifier.weight(1f),
            style = AltiusType.Label,
            color = AltiusColors.Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.width(TICK_WIDTH))
    }
}

/**
 * One set. The [current] one can be typed into and has the step buttons under it;
 * [number] is its place among the working sets.
 */
@Composable
fun SetItem(
    row: SetRow,
    number: Int,
    current: Boolean,
    onSelect: () -> Unit,
    onChange: (SetLog) -> Unit,
) {
    val set = row.set
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (current) CurrentRow else Color.Transparent),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !current, onClickLabel = stringResource(R.string.set_select), onClick = onSelect)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val label = when (set.type) {
                SetType.WARMUP -> stringResource(R.string.set_warmup_short)
                SetType.WORKING -> number.toString()
                SetType.DROPSET -> stringResource(R.string.set_drop_short)
            }
            Box(
                Modifier
                    .width(LABEL_WIDTH)
                    .height(48.dp)
                    .clickable(enabled = current, onClickLabel = stringResource(R.string.set_type)) {
                        onChange(set.copy(type = SetType.entries[(set.type.ordinal + 1) % SetType.entries.size]))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = AltiusColors.Muted, fontSize = 13.sp)
            }

            val muted = set.type == SetType.WARMUP
            if (current) {
                WeightField(set, onChange, Modifier.weight(1f))
                RepsField(set, onChange, Modifier.weight(1f))
            } else {
                Value(formatKg(set.weight), muted, Modifier.weight(1f))
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Value(set.reps.toString(), muted, Modifier)
                    if (row.records.isNotEmpty()) Badge(row.records)
                }
            }

            val tick = stringResource(R.string.set_done)
            Box(
                Modifier
                    .width(TICK_WIDTH)
                    .height(48.dp)
                    .toggleable(value = set.done, role = Role.Checkbox) { onChange(set.copy(done = it)) }
                    .semantics { contentDescription = tick },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (set.done) AltiusColors.Ink else Color.Transparent)
                        .border(1.5.dp, if (set.done) AltiusColors.Ink else AltiusColors.SurfaceSelected, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (set.done) Text("✓", color = AltiusColors.Background, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (current) Steps(set, row.records, onChange)
    }
}

@Composable
private fun Value(text: String, muted: Boolean, modifier: Modifier) {
    Text(
        text,
        modifier,
        color = if (muted) AltiusColors.Muted else AltiusColors.Ink,
        fontSize = 17.sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Badge(records: Set<Record>) {
    val names = records.map { stringResource(it.label()) }.joinToString()
    Text(
        stringResource(R.string.record_badge),
        Modifier
            .padding(start = 6.dp)
            .border(1.dp, AltiusColors.Ink, RoundedCornerShape(5.dp))
            .padding(horizontal = 4.dp)
            .semantics { contentDescription = names },
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
    )
}

/** −2.5 / +2.5 kg, −1 / +1 rep, and how many reps were left. */
@Composable
private fun Steps(set: SetLog, records: Set<Record>, onChange: (SetLog) -> Unit) {
    Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val size = Modifier.weight(1f).height(STEP_HEIGHT)
            Chip("−2.5", { onChange(set.copy(weight = (set.weight - WEIGHT_STEP).coerceAtLeast(0.0))) }, size)
            Chip("+2.5", { onChange(set.copy(weight = set.weight + WEIGHT_STEP)) }, size)
            Spacer(Modifier.width(6.dp))
            Chip("−1", { onChange(set.copy(reps = (set.reps - 1).coerceAtLeast(0))) }, size)
            Chip("+1", { onChange(set.copy(reps = set.reps + 1)) }, size)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.rir), color = AltiusColors.Muted, fontSize = 12.sp)
            (0..3).forEach { rir ->
                Chip(
                    text = if (rir == 3) "3+" else rir.toString(),
                    onClick = { onChange(set.copy(rir = if (set.rir == rir) null else rir)) },
                    modifier = Modifier.weight(1f).height(STEP_HEIGHT),
                    selected = set.rir == rir,
                )
            }
        }
        if (records.isNotEmpty()) {
            Text(
                stringResource(R.string.record_line, records.map { stringResource(it.label()) }.joinToString()),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun WeightField(set: SetLog, onChange: (SetLog) -> Unit, modifier: Modifier) {
    NumberField(
        id = set.id,
        value = if (set.weight == 0.0) "" else formatKg(set.weight),
        matches = { text -> (if (text.isBlank()) 0.0 else parseKg(text)) == set.weight },
        onText = { text ->
            val weight = if (text.isBlank()) 0.0 else parseKg(text)
            if (weight != null) onChange(set.copy(weight = weight))
        },
        allowed = { it.length <= 6 && it.all { char -> char.isDigit() || char == '.' || char == ',' } },
        keyboard = KeyboardType.Decimal,
        description = stringResource(R.string.kg_header),
        modifier = modifier,
    )
}

@Composable
private fun RepsField(set: SetLog, onChange: (SetLog) -> Unit, modifier: Modifier) {
    NumberField(
        id = set.id,
        value = if (set.reps == 0) "" else set.reps.toString(),
        matches = { text -> (text.toIntOrNull() ?: 0) == set.reps },
        onText = { text -> onChange(set.copy(reps = text.toIntOrNull() ?: 0)) },
        allowed = { it.length <= 3 && it.all(Char::isDigit) },
        keyboard = KeyboardType.Number,
        description = stringResource(R.string.reps_header),
        modifier = modifier,
    )
}

/** A number typed in place. Focusing it selects everything, ready to type over. */
@Composable
private fun NumberField(
    id: Long,
    value: String,
    matches: (String) -> Boolean,
    onText: (String) -> Unit,
    allowed: (String) -> Boolean,
    keyboard: KeyboardType,
    description: String,
    modifier: Modifier,
) {
    val field = remember(id) { TextFieldState(value) }
    var focused by remember(id) { mutableStateOf(false) }
    val same by rememberUpdatedState(matches)
    val report by rememberUpdatedState(onText)
    // What is typed is saved.
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { if (!same(it)) report(it) }
    }
    // Changes made elsewhere, by the step buttons or a suggestion, are shown.
    LaunchedEffect(field, value) {
        if (!matches(field.text.toString())) field.setTextAndPlaceCursorAtEnd(value)
    }
    LaunchedEffect(focused) {
        if (focused) {
            // After the tap has placed the cursor.
            delay(50)
            field.edit { selection = TextRange(0, length) }
        }
    }
    BasicTextField(
        state = field,
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = description },
        inputTransformation = InputTransformation { if (!allowed(asCharSequence().toString())) revertAllChanges() },
        textStyle = AltiusType.Body.copy(color = AltiusColors.Ink, fontSize = 20.sp, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Done),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(AltiusColors.Ink),
        decorator = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (field.text.isEmpty()) Text("0", color = AltiusColors.Muted, fontSize = 20.sp)
                inner()
            }
        },
    )
}
