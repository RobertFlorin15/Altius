package io.github.robertflorin15.altius.core.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.robertflorin15.altius.R

/** "5 min", "1 h" or "1 h 30". */
@Composable
fun durationLabel(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
    minutes % 60 == 0 -> stringResource(R.string.duration_hours, minutes / 60)
    else -> stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
}
