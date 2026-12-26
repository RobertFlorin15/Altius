package io.github.robertflorin15.altius.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.DitherRing

/** Today's counts. Charts and time per app come in phase 3. */
@Composable
fun TodayScreen(modifier: Modifier = Modifier) {
    val viewModel: TodayViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            DitherRing(Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.opens.toString(), style = AltiusType.Display)
                Text(pluralStringResource(R.plurals.opens_today, state.opens), color = AltiusColors.Muted)
            }
        }
        Text(
            text = if (state.opens == 0) {
                stringResource(R.string.today_empty)
            } else {
                stringResource(R.string.today_closed, state.closed)
            },
            color = AltiusColors.Muted,
            textAlign = TextAlign.Center,
        )
    }
}
