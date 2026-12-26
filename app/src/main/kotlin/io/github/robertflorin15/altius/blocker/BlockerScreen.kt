package io.github.robertflorin15.altius.blocker

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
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
import io.github.robertflorin15.altius.core.design.Chip
import io.github.robertflorin15.altius.core.design.CountdownButton
import io.github.robertflorin15.altius.core.design.DitherRing
import io.github.robertflorin15.altius.core.design.PrimaryButton
import io.github.robertflorin15.altius.core.design.durationLabel
import kotlinx.coroutines.delay

private const val PAUSE_SECONDS = 5

/** Choices on "How long do you need?", in minutes. */
private val TIME_CHOICES = listOf(1, 3, 5, 10, 15, 20, 30, 45, 60, 90)

/**
 * Close is the big button, and Continue waits a few seconds: in the one sec study
 * the option to dismiss mattered most, then the delay; messages did not help.
 */
@Composable
fun BlockerScreen(
    appName: String,
    stop: Stop,
    opensToday: Int?,
    pickingTime: Boolean,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    onPickMinutes: (Int) -> Unit,
) {
    val blocked = stop.mode == AppMode.BLOCK
    val overLimit = stop.reason == StopReason.LIMIT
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
                    when {
                        overLimit -> R.string.blocker_limit_label
                        blocked -> R.string.blocker_blocked_label
                        stop.reason == StopReason.TIME_UP -> R.string.blocker_time_up_label
                        else -> R.string.blocker_paused_label
                    },
                    appName,
                ).uppercase(),
                style = AltiusType.Label,
                color = if (overLimit) AltiusColors.Alert else AltiusColors.Muted,
            )
            // The ring shrinks when "How long?" needs the room.
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(32.dp))
                Box(
                    Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 320.dp)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    DitherRing(Modifier.fillMaxSize())
                    if (blocked) {
                        LockGlyph(if (overLimit) AltiusColors.Alert else AltiusColors.Ink)
                    } else {
                        OpensCount(opensToday)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Details(appName, stop)
            }
            if (pickingTime) {
                HowLong(onPickMinutes, onClose)
            } else {
                PrimaryButton(stringResource(R.string.blocker_close), onClose)
                if (!blocked) {
                    Spacer(Modifier.height(10.dp))
                    DelayedContinue(appName, onContinue)
                }
            }
        }
    }
}

@Composable
private fun Details(appName: String, stop: Stop) {
    val used = stop.usedMin
    val limit = stop.limitMin
    val usedOfLimit = if (used != null && limit != null) {
        stringResource(R.string.blocker_used_of_limit, used.coerceAtMost(limit), limit)
    } else {
        null
    }
    when {
        stop.reason == StopReason.LIMIT -> Title(stringResource(R.string.blocker_limit_title), usedOfLimit)
        stop.mode == AppMode.BLOCK -> Title(
            stringResource(R.string.blocker_blocked_title, appName),
            stringResource(R.string.blocker_blocked_hint),
        )
        usedOfLimit != null -> Text(usedOfLimit, color = AltiusColors.Muted)
    }
}

@Composable
private fun Title(title: String, hint: String?) {
    Text(title, style = AltiusType.Title, textAlign = TextAlign.Center)
    if (hint != null) {
        Spacer(Modifier.height(8.dp))
        Text(hint, color = AltiusColors.Muted, textAlign = TextAlign.Center)
    }
}

/** The choice limits how long "Continue" lasts; Close stays one tap away. */
@Composable
private fun HowLong(onPick: (Int) -> Unit, onClose: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.how_long_title), style = AltiusType.Title)
        Spacer(Modifier.height(16.dp))
        TIME_CHOICES.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { minutes ->
                    Chip(durationLabel(minutes), onClick = { onPick(minutes) }, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton(stringResource(R.string.blocker_close), onClose)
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
private fun LockGlyph(color: Color) {
    Canvas(Modifier.size(width = 56.dp, height = 72.dp)) {
        val unit = size.width / 56f
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(12 * unit, 5 * unit),
            size = Size(32 * unit, 32 * unit),
            style = Stroke(width = 6 * unit, cap = StrokeCap.Butt),
        )
        listOf(12f, 44f).forEach { x ->
            drawLine(color, Offset(x * unit, 21 * unit), Offset(x * unit, 33 * unit), 6 * unit)
        }
        drawRoundRect(
            color = color,
            topLeft = Offset(3 * unit, 32 * unit),
            size = Size(50 * unit, 38 * unit),
            cornerRadius = CornerRadius(9 * unit),
        )
    }
}

@Preview
@Composable
private fun PausePreview() {
    AltiusTheme {
        BlockerScreen("Instagram", Stop("insta", AppMode.PAUSE, StopReason.RULE, 12, 30), 7, false, {}, {}, {})
    }
}

@Preview
@Composable
private fun HowLongPreview() {
    AltiusTheme { BlockerScreen("Instagram", Stop("insta", AppMode.PAUSE, StopReason.RULE), 7, true, {}, {}, {}) }
}

@Preview
@Composable
private fun LimitPreview() {
    AltiusTheme {
        BlockerScreen("TikTok", Stop("tiktok", AppMode.BLOCK, StopReason.LIMIT, 30, 30), null, false, {}, {}, {})
    }
}
