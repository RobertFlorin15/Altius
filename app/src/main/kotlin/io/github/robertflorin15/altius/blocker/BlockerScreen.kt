package io.github.robertflorin15.altius.blocker

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusTheme
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.CountdownButton
import io.github.robertflorin15.altius.core.design.DitherRing
import io.github.robertflorin15.altius.core.design.PrimaryButton
import kotlinx.coroutines.delay

private const val PAUSE_SECONDS = 5

/**
 * Close is the big button, and Continue waits a few seconds: in the one sec study
 * the option to dismiss mattered most, then the delay; messages did not help.
 */
@Composable
fun BlockerScreen(
    appName: String,
    mode: AppMode,
    opensToday: Int?,
    onClose: () -> Unit,
    onContinue: () -> Unit,
) {
    val blocked = mode == AppMode.BLOCK
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(
                    if (blocked) R.string.blocker_blocked_label else R.string.blocker_paused_label,
                    appName,
                ).uppercase(),
                style = AltiusType.Label,
                color = AltiusColors.Muted,
            )
            Spacer(Modifier.height(32.dp))
            Box(
                Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                DitherRing(Modifier.fillMaxSize())
                if (blocked) LockGlyph() else OpensCount(opensToday)
            }
            if (blocked) {
                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.blocker_blocked_title, appName), style = AltiusType.Title)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.blocker_blocked_hint),
                    color = AltiusColors.Muted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton(stringResource(R.string.blocker_close), onClose)
            if (!blocked) {
                Spacer(Modifier.height(10.dp))
                DelayedContinue(appName, onContinue)
            }
        }
    }
}

@Composable
private fun DelayedContinue(appName: String, onContinue: () -> Unit) {
    var remaining by rememberSaveable(appName) { mutableIntStateOf(PAUSE_SECONDS) }
    LaunchedEffect(appName) {
        while (remaining > 0) {
            delay(1_000)
            remaining--
        }
    }
    val progress by animateFloatAsState(
        targetValue = 1f - (remaining - 1).coerceAtLeast(0) / PAUSE_SECONDS.toFloat(),
        animationSpec = tween(1_000, easing = LinearEasing),
        label = "pause progress",
    )
    CountdownButton(
        text = if (remaining > 0) {
            stringResource(R.string.blocker_continue_in, remaining)
        } else {
            stringResource(R.string.blocker_continue)
        },
        progress = progress,
        enabled = remaining == 0,
        onClick = onContinue,
    )
}

@Composable
private fun OpensCount(opens: Int?) {
    if (opens == null) return
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(opens.toString(), style = AltiusType.Display)
        Text(pluralStringResource(R.plurals.opens_today, opens), color = AltiusColors.Muted)
    }
}

@Composable
private fun LockGlyph() {
    Canvas(Modifier.size(width = 56.dp, height = 72.dp)) {
        val unit = size.width / 56f
        drawArc(
            color = AltiusColors.Ink,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(12 * unit, 5 * unit),
            size = Size(32 * unit, 32 * unit),
            style = Stroke(width = 6 * unit, cap = StrokeCap.Butt),
        )
        listOf(12f, 44f).forEach { x ->
            drawLine(AltiusColors.Ink, Offset(x * unit, 21 * unit), Offset(x * unit, 33 * unit), 6 * unit)
        }
        drawRoundRect(
            color = AltiusColors.Ink,
            topLeft = Offset(3 * unit, 32 * unit),
            size = Size(50 * unit, 38 * unit),
            cornerRadius = CornerRadius(9 * unit),
        )
    }
}

@Preview
@Composable
private fun PausePreview() {
    AltiusTheme { BlockerScreen("Instagram", AppMode.PAUSE, 7, {}, {}) }
}

@Preview
@Composable
private fun BlockPreview() {
    AltiusTheme { BlockerScreen("TikTok", AppMode.BLOCK, null, {}, {}) }
}
