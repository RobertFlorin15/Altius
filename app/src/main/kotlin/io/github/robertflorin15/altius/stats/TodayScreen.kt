package io.github.robertflorin15.altius.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AlertBanner
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.durationLabel
import io.github.robertflorin15.altius.rules.AppIcon

/** Time on the apps in Rules, the past days, and what was closed today. */
@Composable
fun TodayScreen(onNeedUsageAccess: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: TodayViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    val current = state ?: return
    if (!current.hasRules) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.today_empty), color = AltiusColors.Muted, textAlign = TextAlign.Center)
        }
        return
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (current.scrollMin == null) {
            AlertBanner(
                text = stringResource(R.string.today_usage_banner),
                action = stringResource(R.string.service_off_action),
                onAction = onNeedUsageAccess,
            )
        } else {
            Scroll(current.scrollMin, current.averageMin)
            Spacer(Modifier.height(16.dp))
            DotChart(current.chart, stringResource(R.string.today_chart, CHART_DAYS))
            Spacer(Modifier.height(24.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Label(stringResource(R.string.today_weeks, HEATMAP_WEEKS))
            Label(stringResource(R.string.today_under_limit))
        }
        Spacer(Modifier.height(8.dp))
        Heatmap(current.heatmap, stringResource(R.string.today_heatmap))
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(if (current.hasLimits) R.string.today_brighter else R.string.today_no_limits),
            color = AltiusColors.Muted,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(20.dp))
        Closed(current.closed, current.opens)
        if (current.scrollMin != null) {
            Spacer(Modifier.height(12.dp))
            current.apps.forEach { AppRow(it) }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = AltiusType.Label, color = AltiusColors.Muted)
}

@Composable
private fun Scroll(minutes: Int, average: Int?) {
    Label(stringResource(R.string.today_scroll))
    val unit = SpanStyle(fontSize = 22.sp, color = AltiusColors.Muted)
    val hours = stringResource(R.string.unit_hours)
    val mins = stringResource(R.string.unit_minutes)
    Text(
        buildAnnotatedString {
            if (minutes >= 60) {
                append("${minutes / 60}")
                withStyle(unit) { append(" $hours ") }
            }
            append("${minutes % 60}")
            withStyle(unit) { append(" $mins") }
        },
        style = AltiusType.Display,
    )
    Text(
        if (average == null) {
            stringResource(R.string.today_on_rules)
        } else {
            stringResource(R.string.today_average, durationLabel(average))
        },
        color = AltiusColors.Muted,
    )
}

@Composable
private fun Closed(closed: Int, opens: Int) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AltiusColors.Surface)
            .padding(16.dp),
    ) {
        Label(stringResource(R.string.today_closed))
        Text(
            buildAnnotatedString {
                append("$closed")
                withStyle(SpanStyle(color = AltiusColors.Muted)) { append("/$opens") }
            },
            style = AltiusType.Heading,
        )
    }
}

@Composable
private fun AppRow(appTime: AppTime) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(appTime.app)
        Spacer(Modifier.width(12.dp))
        Text(appTime.app.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(durationLabel(appTime.minutes), color = AltiusColors.Muted)
    }
}
