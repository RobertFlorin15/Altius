package io.github.robertflorin15.altius.blocker

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.ConsentScreen

/**
 * Says what the Accessibility service sees and keeps, and asks for consent, before
 * sending the user to Settings. Google Play requires this for non-accessibility apps.
 */
@Composable
fun AccessibilityDisclosureScreen(onAgree: () -> Unit, onDecline: () -> Unit) {
    ConsentScreen(
        title = stringResource(R.string.disclosure_title),
        intro = stringResource(R.string.disclosure_intro),
        points = listOf(
            stringResource(R.string.disclosure_sees_title) to stringResource(R.string.disclosure_sees),
            stringResource(R.string.disclosure_keeps_title) to stringResource(R.string.disclosure_keeps),
            stringResource(R.string.disclosure_where_title) to stringResource(R.string.disclosure_where),
        ),
        hint = stringResource(R.string.disclosure_hint),
        agreeText = stringResource(R.string.disclosure_agree),
        declineText = stringResource(R.string.disclosure_decline),
        onAgree = onAgree,
        onDecline = onDecline,
    )
}
