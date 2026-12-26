package io.github.robertflorin15.altius.usage

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.core.design.ConsentScreen

/** Says why daily limits need "Usage access" before sending the user to Settings. */
@Composable
fun UsageAccessScreen(onAgree: () -> Unit, onDecline: () -> Unit) {
    ConsentScreen(
        title = stringResource(R.string.usage_title),
        intro = stringResource(R.string.usage_intro),
        points = listOf(
            stringResource(R.string.disclosure_sees_title) to stringResource(R.string.usage_sees),
            stringResource(R.string.disclosure_where_title) to stringResource(R.string.disclosure_where),
        ),
        hint = stringResource(R.string.usage_hint),
        agreeText = stringResource(R.string.usage_agree),
        declineText = stringResource(R.string.disclosure_decline),
        onAgree = onAgree,
        onDecline = onDecline,
    )
}

/** Altius' own usage access page where the phone has one, else the list of apps. */
fun Context.openUsageAccessSettings() {
    val list = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    try {
        startActivity(Intent(list).setData(Uri.fromParts("package", packageName, null)))
    } catch (_: ActivityNotFoundException) {
        startActivity(list)
    }
}
