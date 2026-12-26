package io.github.robertflorin15.altius.blocker

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.AltiusType
import io.github.robertflorin15.altius.core.design.OutlineButton
import io.github.robertflorin15.altius.core.design.PrimaryButton

/**
 * Says what the Accessibility service sees and keeps, and asks for consent, before
 * sending the user to Settings. Google Play requires this for non-accessibility apps.
 */
@Composable
fun AccessibilityDisclosureScreen(onAgree: () -> Unit, onDecline: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.disclosure_title), style = AltiusType.Heading)
            Text(stringResource(R.string.disclosure_intro))
            Point(R.string.disclosure_sees_title, R.string.disclosure_sees)
            Point(R.string.disclosure_keeps_title, R.string.disclosure_keeps)
            Point(R.string.disclosure_where_title, R.string.disclosure_where)
            Text(stringResource(R.string.disclosure_hint), color = AltiusColors.Muted)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(stringResource(R.string.disclosure_agree), onAgree)
        Spacer(Modifier.height(10.dp))
        OutlineButton(stringResource(R.string.disclosure_decline), onDecline)
    }
}

@Composable
private fun Point(@StringRes title: Int, @StringRes body: Int) {
    Column {
        Text(stringResource(title).uppercase(), style = AltiusType.Label, color = AltiusColors.Muted)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(body))
    }
}
