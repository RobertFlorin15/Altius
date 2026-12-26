package io.github.robertflorin15.altius.blocker

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.AppMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Learns which app comes to the front and puts [BlockerActivity] over ruled apps.
 * It cannot read window content (see res/xml/accessibility_service.xml).
 */
class AppWatchService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var rules: Map<String, AppMode> = emptyMap()
    private var neverBlocked: Set<String> = emptySet()
    private val activityCache = HashMap<String, Boolean>()

    override fun onServiceConnected() {
        neverBlocked = protectedPackages(this)
        scope.launch {
            altius.database.rules().observeAll().collect { list ->
                rules = list.associate { it.packageName to it.mode }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        val mode = altius.gate.onWindow(
            packageName = packageName,
            isActivity = isActivity(packageName, event.className),
            mode = rules[packageName].takeUnless { packageName in neverBlocked },
            now = SystemClock.elapsedRealtime(),
        ) ?: return
        // Allowed from the background because the system binds this service.
        startActivity(BlockerActivity.intent(this, packageName, mode))
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun isActivity(packageName: String, className: CharSequence?): Boolean {
        val name = className?.toString() ?: return false
        return activityCache.getOrPut("$packageName/$name") {
            try {
                packageManager.getActivityInfo(ComponentName(packageName, name), 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }
}
