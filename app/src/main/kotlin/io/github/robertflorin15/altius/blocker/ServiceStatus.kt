package io.github.robertflorin15.altius.blocker

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

private fun Context.isAppWatchEnabled(): Boolean =
    getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any {
            val service = it.resolveInfo.serviceInfo
            service.packageName == packageName && service.name == AppWatchService::class.java.name
        }

/** Whether the service is on. Checked again when the user comes back from Settings. */
@Composable
fun rememberAppWatchEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(context.isAppWatchEnabled()) }
    LifecycleResumeEffect(context) {
        enabled = context.isAppWatchEnabled()
        onPauseOrDispose {}
    }
    return enabled
}
