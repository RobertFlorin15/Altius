package io.github.robertflorin15.altius.core.design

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
import androidx.compose.ui.unit.dp

/**
 * Explains an access before sending the user to Settings, and asks for consent.
 * [points] are pairs of a short heading and its text.
 */
@Composable
fun ConsentScreen(
    title: String,
    intro: String,
    points: List<Pair<String, String>>,
    hint: String,
    agreeText: String,
    declineText: String,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Text(title, style = AltiusType.Heading)
            Text(intro)
            points.forEach { (heading, body) ->
                Column {
                    Text(heading.uppercase(), style = AltiusType.Label, color = AltiusColors.Muted)
                    Spacer(Modifier.height(4.dp))
                    Text(body)
                }
            }
            Text(hint, color = AltiusColors.Muted)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(agreeText, onAgree)
        Spacer(Modifier.height(10.dp))
        OutlineButton(declineText, onDecline)
    }
}
