package io.github.robertflorin15.altius

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusTheme
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.DitherRing

/** Top-level screens. Their content moves to feature packages when it gets built. */
private enum class Tab(@StringRes val label: Int, @StringRes val placeholder: Int) {
    Today(R.string.tab_today, R.string.today_placeholder),
    Rules(R.string.tab_rules, R.string.rules_placeholder),
}

@Composable
fun AltiusApp() {
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    // Surface paints the background and makes ink the default text color.
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Header()
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Placeholder(tab)
            }
            // Navigation sits at the bottom, in thumb reach.
            BottomTabs(selected = tab, onSelect = { tab = it })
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
private fun Placeholder(tab: Tab) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        DitherRing(Modifier.size(260.dp))
        Text(stringResource(tab.placeholder), color = AltiusColors.Muted)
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

@Preview
@Composable
private fun AltiusAppPreview() {
    AltiusTheme { AltiusApp() }
}
