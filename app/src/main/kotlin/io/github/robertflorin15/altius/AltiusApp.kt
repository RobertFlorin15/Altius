package io.github.robertflorin15.altius

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.robertflorin15.altius.blocker.AccessibilityDisclosureScreen
import io.github.robertflorin15.altius.blocker.rememberAppWatchEnabled
import io.github.robertflorin15.altius.core.design.AlertBanner
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.gym.BackupScreen
import io.github.robertflorin15.altius.gym.GymScreen
import io.github.robertflorin15.altius.gym.RecoveryScreen
import io.github.robertflorin15.altius.gym.SplitScreen
import io.github.robertflorin15.altius.gym.WorkoutScreen
import io.github.robertflorin15.altius.rules.AddAppScreen
import io.github.robertflorin15.altius.rules.RulesScreen
import io.github.robertflorin15.altius.stats.TodayScreen
import io.github.robertflorin15.altius.usage.UsageAccessScreen
import io.github.robertflorin15.altius.usage.openUsageAccessSettings

private enum class Tab(@StringRes val label: Int) {
    Today(R.string.tab_today),
    Gym(R.string.tab_gym),
    Rules(R.string.tab_rules),
}

/** Full-screen steps on top of the tabs. */
private enum class Step { AddApp, Consent, UsageAccess, Workout, Split, Recovery, Backup }

@Composable
fun AltiusApp() {
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    var step by rememberSaveable { mutableStateOf<Step?>(null) }
    val context = LocalContext.current
    BackHandler(enabled = step != null) { step = null }

    // Surface paints the background and makes ink the default text color.
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            when (step) {
                Step.AddApp -> AddAppScreen(onDone = { step = null })
                Step.Consent -> AccessibilityDisclosureScreen(
                    onAgree = {
                        step = null
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onDecline = { step = null },
                )
                Step.UsageAccess -> UsageAccessScreen(
                    onAgree = {
                        step = null
                        context.openUsageAccessSettings()
                    },
                    onDecline = { step = null },
                )
                Step.Workout -> WorkoutScreen(onBack = { step = null })
                Step.Split -> SplitScreen(onBack = { step = null })
                Step.Recovery -> RecoveryScreen(onBack = { step = null })
                Step.Backup -> BackupScreen(onBack = { step = null })
                null -> {
                    Header()
                    if (!rememberAppWatchEnabled()) {
                        AlertBanner(
                            text = stringResource(R.string.service_off_title),
                            action = stringResource(R.string.service_off_action),
                            onAction = { step = Step.Consent },
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            Tab.Today -> TodayScreen(onNeedUsageAccess = { step = Step.UsageAccess })
                            Tab.Gym -> GymScreen(
                                onOpenWorkout = { step = Step.Workout },
                                onEditSplit = { step = Step.Split },
                                onRecovery = { step = Step.Recovery },
                                onBackup = { step = Step.Backup },
                            )
                            Tab.Rules -> RulesScreen(
                                onAddApp = { step = Step.AddApp },
                                onNeedUsageAccess = { step = Step.UsageAccess },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Navigation sits at the bottom, in thumb reach.
                    BottomTabs(selected = tab, onSelect = { tab = it })
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
        )
        Text(stringResource(R.string.wordmark), style = AltiusType.Wordmark)
    }
}

@Composable
private fun BottomTabs(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(AltiusColors.Surface)
            .padding(6.dp)
            .selectableGroup(),
    ) {
        Tab.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) AltiusColors.Ink else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab) { onSelect(tab) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(tab.label),
                    color = if (isSelected) AltiusColors.Background else AltiusColors.Muted,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
