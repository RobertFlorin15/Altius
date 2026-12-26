package io.github.robertflorin15.altius.core.design

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.AppMode

private val ButtonShape = RoundedCornerShape(18.dp)

/** A small choice in a row or grid, such as a number of minutes. */
@Composable
fun Chip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AltiusColors.Ink else AltiusColors.SurfaceSelected)
            .selectable(selected = selected, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) AltiusColors.Background else AltiusColors.Ink,
            fontSize = 13.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(ButtonShape)
            .background(AltiusColors.Ink)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = AltiusColors.Background, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(ButtonShape)
            .border(BorderStroke(1.dp, AltiusColors.Outline), ButtonShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text)
    }
}

/** A button that fills up while it waits and only then can be pressed. */
@Composable
fun CountdownButton(text: String, progress: Float, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(ButtonShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(AltiusColors.Surface),
        )
        Text(text, color = if (enabled) AltiusColors.Ink else AltiusColors.Muted)
    }
}

@StringRes
private fun AppMode.label(): Int = when (this) {
    AppMode.ALLOW -> R.string.mode_allow
    AppMode.PAUSE -> R.string.mode_pause
    AppMode.BLOCK -> R.string.mode_block
}

/** A missing permission the user can fix. Amber, as for limits. */
@Composable
fun AlertBanner(text: String, action: String, onAction: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .border(1.dp, AltiusColors.Alert, shape)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), color = AltiusColors.Alert)
        TextButton(onClick = onAction) { Text(action) }
    }
}

/** Allow / Pause / Block, one choice per app. Block is the loudest. */
@Composable
fun ModePicker(selected: AppMode, onSelect: (AppMode) -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(AltiusColors.Surface)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        AppMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val background = when {
                !isSelected -> Color.Transparent
                mode == AppMode.BLOCK -> AltiusColors.Ink
                else -> AltiusColors.SurfaceSelected
            }
            val content = when {
                !isSelected -> AltiusColors.Muted
                mode == AppMode.BLOCK -> AltiusColors.Background
                else -> AltiusColors.Ink
            }
            Text(
                text = stringResource(mode.label()),
                color = content,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(background)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(mode) }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
            )
        }
    }
}
