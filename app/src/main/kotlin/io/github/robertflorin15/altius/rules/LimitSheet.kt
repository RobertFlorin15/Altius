package io.github.robertflorin15.altius.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.Chip
import io.github.robertflorin15.altius.core.design.durationLabel

/** Daily limit choices, in minutes. Null is no limit. */
private val LIMIT_CHOICES: List<Int?> = listOf(null, 5, 15, 30, 45, 60, 90, 120, 180)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LimitSheet(appName: String, current: Int?, onPick: (Int?) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Always fully open: the choices are short.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = AltiusColors.Surface,
        contentColor = AltiusColors.Ink,
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Text(stringResource(R.string.limit_sheet_title, appName), style = AltiusType.Title)
            Spacer(Modifier.height(16.dp))
            LIMIT_CHOICES.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { minutes ->
                        Chip(
                            text = if (minutes == null) stringResource(R.string.limit_none) else durationLabel(minutes),
                            onClick = { onPick(minutes) },
                            modifier = Modifier.weight(1f),
                            selected = minutes == current,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.limit_sheet_hint), color = AltiusColors.Muted)
            Spacer(Modifier.height(24.dp))
        }
    }
}
