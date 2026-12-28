package io.github.robertflorin15.altius.gym

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.Equipment
import io.github.robertflorin15.altius.core.data.MuscleGroup
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.Chip
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** The app is in English, so day names are too, whatever the phone says. */
fun dayName(dayOfWeek: Int, style: TextStyle = TextStyle.FULL): String =
    DayOfWeek.of(dayOfWeek).getDisplayName(style, Locale.ENGLISH)

@StringRes
fun MuscleGroup.label(): Int = when (this) {
    MuscleGroup.CHEST -> R.string.muscle_chest
    MuscleGroup.BACK -> R.string.muscle_back
    MuscleGroup.LOWER_BACK -> R.string.muscle_lower_back
    MuscleGroup.SHOULDERS -> R.string.muscle_shoulders
    MuscleGroup.BICEPS -> R.string.muscle_biceps
    MuscleGroup.TRICEPS -> R.string.muscle_triceps
    MuscleGroup.FOREARMS -> R.string.muscle_forearms
    MuscleGroup.ABS -> R.string.muscle_abs
    MuscleGroup.GLUTES -> R.string.muscle_glutes
    MuscleGroup.QUADS -> R.string.muscle_quads
    MuscleGroup.HAMSTRINGS -> R.string.muscle_hamstrings
    MuscleGroup.CALVES -> R.string.muscle_calves
}

@StringRes
fun Equipment.label(): Int = when (this) {
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
    Equipment.OTHER -> R.string.equipment_other
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = AltiusColors.Muted) {
    Text(text.uppercase(), modifier, style = AltiusType.Label, color = color)
}

/** Back arrow and a title, on top of a full-screen step. */
@Composable
fun BackHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Spacer(Modifier.width(8.dp))
        Text(title, style = AltiusType.Title, maxLines = 1)
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AltiusColors.Surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        content = content,
    )
}

/** A round button with a sign such as + or !, read aloud as [description]. */
@Composable
fun RoundButton(
    sign: String,
    description: String,
    onClick: () -> Unit,
    color: Color = AltiusColors.Ink,
    outline: Color = AltiusColors.Outline,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.dp, outline, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(sign, color = color, fontSize = 17.sp)
    }
}

/** A label with − and + around a number. */
@Composable
fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f), color = AltiusColors.Muted)
        RoundButton("−", stringResource(R.string.less, label), { if (value > range.first) onChange(value - 1) })
        Text(value.toString(), Modifier.widthIn(min = 28.dp), textAlign = TextAlign.Center)
        RoundButton("+", stringResource(R.string.more, label), { if (value < range.last) onChange(value + 1) })
    }
}

/** Chips in rows of [columns]; several can be selected. */
@Composable
fun <T> ChipGrid(
    choices: List<T>,
    selected: (T) -> Boolean,
    label: @Composable (T) -> String,
    onPick: (T) -> Unit,
    columns: Int = 3,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { choice ->
                    Chip(label(choice), { onPick(choice) }, Modifier.weight(1f), selected = selected(choice))
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f).height(1.dp)) }
            }
        }
    }
}

@Composable
fun fieldColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = AltiusColors.Surface,
    unfocusedContainerColor = AltiusColors.Surface,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
)

/** Asks for one line of text. */
@Composable
fun TextDialog(title: String, initial: String, confirm: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AltiusColors.Surface,
        title = { Text(title, style = AltiusType.Title) },
        text = { TextField(text, { text = it.take(80) }, singleLine = true, colors = fieldColors()) },
        confirmButton = { TextButton(onClick = { onDone(text.trim()) }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Asks before something that cannot be undone. */
@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AltiusColors.Surface,
        title = { Text(title, style = AltiusType.Title) },
        text = { Text(body, style = AltiusType.Body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
