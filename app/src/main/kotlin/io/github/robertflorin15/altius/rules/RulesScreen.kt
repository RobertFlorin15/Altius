package io.github.robertflorin15.altius.rules

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.design.AlertBanner
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.ModePicker
import io.github.robertflorin15.altius.core.design.OutlineButton

@Composable
fun RulesScreen(onAddApp: () -> Unit, onNeedUsageAccess: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: RulesViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Column(modifier.fillMaxSize()) {
        Text(stringResource(R.string.rules_label).uppercase(), style = AltiusType.Label, color = AltiusColors.Muted)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.rules_title), style = AltiusType.Heading)
        Spacer(Modifier.height(8.dp))

        val current = state
        if (current != null && !current.hasUsageAccess && current.managed.any { it.rule.dailyLimitMin != null }) {
            AlertBanner(
                text = stringResource(R.string.rules_usage_banner),
                action = stringResource(R.string.service_off_action),
                onAction = onNeedUsageAccess,
            )
        }
        val managed = current?.managed
        when {
            managed == null -> Empty(stringResource(R.string.loading_apps), Modifier.weight(1f))
            managed.isEmpty() -> Empty(stringResource(R.string.rules_empty), Modifier.weight(1f))
            else -> LazyColumn(Modifier.weight(1f)) {
                items(managed, key = { it.app.packageName }) { managedApp ->
                    RuleRow(
                        managedApp,
                        onEditLimit = { editing = managedApp.app.packageName },
                        onMode = { viewModel.setMode(managedApp.rule, it) },
                    )
                    HorizontalDivider(color = AltiusColors.Surface)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlineButton(stringResource(R.string.rules_add), onAddApp)
    }

    state?.managed?.firstOrNull { it.app.packageName == editing }?.let { managedApp ->
        LimitSheet(
            appName = managedApp.app.label,
            current = managedApp.rule.dailyLimitMin,
            onPick = { minutes ->
                viewModel.setLimit(managedApp.rule, minutes)
                editing = null
                if (minutes != null && state?.hasUsageAccess == false) onNeedUsageAccess()
            },
            onDismiss = { editing = null },
        )
    }
}

/** Tapping the row sets the daily limit; the picker sets the mode. */
@Composable
private fun RuleRow(managedApp: ManagedApp, onEditLimit: () -> Unit, onMode: (AppMode) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.rules_edit_limit), onClick = onEditLimit)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(managedApp.app)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(managedApp.app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            LimitLine(managedApp)
        }
        Spacer(Modifier.width(8.dp))
        ModePicker(managedApp.rule.mode, onMode)
    }
}

@Composable
private fun LimitLine(managedApp: ManagedApp) {
    val limit = managedApp.rule.dailyLimitMin
    val used = managedApp.usedTodayMin
    val text = when {
        limit == null -> stringResource(R.string.rules_no_limit)
        used == null -> stringResource(R.string.rules_limit_no_access, limit)
        else -> stringResource(R.string.rules_used_of_limit, used.coerceAtMost(limit), limit)
    }
    val reached = limit != null && used != null && used >= limit
    Text(text, fontSize = 12.sp, color = if (reached) AltiusColors.Alert else AltiusColors.Muted)
}

@Composable
internal fun AppIcon(app: InstalledApp) {
    Image(
        bitmap = app.icon,
        contentDescription = null,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp)),
    )
}

@Composable
private fun Empty(text: String, modifier: Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(text, color = AltiusColors.Muted, textAlign = TextAlign.Center)
    }
}
