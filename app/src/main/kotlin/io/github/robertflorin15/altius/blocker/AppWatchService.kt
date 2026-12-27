package io.github.robertflorin15.altius.blocker

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.AppRule
import io.github.robertflorin15.altius.usage.UsageReader
import io.github.robertflorin15.altius.usage.saveFinishedDays
import io.github.robertflorin15.altius.widgets.requestWidgetUpdate
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Learns which app comes to the front and puts [BlockerActivity] over ruled apps,
 * also when "How long?" or a daily limit runs out. It cannot read window content
 * (see res/xml/accessibility_service.xml).
 */
class AppWatchService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val usage by lazy { UsageReader(this) }
    private var rules: Map<String, AppRule> = emptyMap()
    private var neverBlocked: Set<String> = emptySet()
    private var homes: Set<String> = emptySet()
    private var foreground: String? = null
    private var timeCheck: Job? = null
    private var connected = false
    private var historySavedOn: LocalDate? = null
    private val activityCache = HashMap<String, Boolean>()

    /** Locking ends "Continue"; unlocking checks the app left in front. */
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                timeCheck?.cancel()
                altius.gate.onScreenOff()
            } else if (!getSystemService(KeyguardManager::class.java).isKeyguardLocked) {
                foreground?.let { enforce(it, isActivity = true, StopReason.RULE) }
                refreshWidgetsOnHome()
            }
        }
    }

    override fun onServiceConnected() {
        neverBlocked = protectedPackages(this)
        homes = homePackages(this)
        val screenEvents = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_SCREEN_ON) // phones without a lock screen
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screen, screenEvents, Context.RECEIVER_NOT_EXPORTED)
        connected = true
        scope.launch {
            altius.database.rules().observeAll().collect { list ->
                rules = list.associateBy { it.packageName }
            }
        }
        // Start the clock right after "Continue", even if no window event follows.
        scope.launch {
            altius.continued.collect { if (it == foreground) enforce(it, isActivity = true, StopReason.RULE) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString()
        if (className == BlockerActivity::class.java.name) return
        saveHistoryOncePerDay()
        val isActivity = isActivity(packageName, className)
        if (isActivity && packageName !in SYSTEM_SURFACES && packageName != foreground) {
            foreground = packageName
            timeCheck?.cancel()
            refreshWidgetsOnHome()
        }
        enforce(packageName, isActivity, StopReason.RULE)
    }

    override fun onInterrupt() = Unit

    /** Android forgets old usage, so history is saved even if Altius is not opened. */
    private fun saveHistoryOncePerDay() {
        val today = LocalDate.now()
        if (today == historySavedOn) return
        historySavedOn = today
        scope.launch { saveFinishedDays(this@AppWatchService) }
    }

    override fun onDestroy() {
        if (connected) unregisterReceiver(screen)
        scope.cancel()
        super.onDestroy()
    }

    /** Widgets are seen on the home screen, so their numbers are refreshed on the way there. */
    private fun refreshWidgetsOnHome() {
        if (foreground in homes) requestWidgetUpdate(this)
    }

    private fun ruleFor(packageName: String): AppRule? =
        rules[packageName].takeUnless { packageName in neverBlocked }

    private fun enforce(packageName: String, isActivity: Boolean, reason: StopReason) {
        val rule = ruleFor(packageName)
        // Only limited apps pay for reading the usage log.
        val used = if (rule?.dailyLimitMin != null) usage.usedToday()?.let { it[packageName] ?: 0L } else null
        val overLimit = rule?.isOverLimit(used) == true
        val mode = altius.gate.onWindow(
            packageName = packageName,
            isActivity = isActivity,
            mode = if (overLimit) AppMode.BLOCK else rule?.mode,
            now = SystemClock.elapsedRealtime(),
        )
        if (mode != null) {
            val stop = Stop(
                packageName = packageName,
                mode = mode,
                reason = if (overLimit) StopReason.LIMIT else reason,
                usedMin = used?.let { (it / 60_000).toInt() },
                limitMin = rule?.dailyLimitMin,
            )
            // Allowed from the background because the system binds this service.
            startActivity(BlockerActivity.intent(this, stop))
        }
        if (isActivity && packageName == foreground && rule != null) scheduleTimeCheck(rule, used)
    }

    /** Wakes up when "How long?" runs out or the daily limit is reached. */
    private fun scheduleTimeCheck(rule: AppRule, usedMillis: Long?) {
        timeCheck?.cancel()
        val packageName = rule.packageName
        val pauseIn = if (rule.mode == AppMode.PAUSE) {
            altius.gate.millisLeft(packageName, SystemClock.elapsedRealtime())
        } else {
            0L
        }
        val limitIn = rule.millisUntilLimit(usedMillis) ?: 0L
        val wait = listOf(pauseIn, limitIn).filter { it > 0 }.minOrNull() ?: return
        val reason = if (wait == pauseIn) StopReason.TIME_UP else StopReason.RULE
        timeCheck = scope.launch {
            delay(wait)
            // With the screen off, unlocking checks again.
            if (foreground == packageName && getSystemService(PowerManager::class.java).isInteractive) {
                enforce(packageName, isActivity = true, reason)
            }
        }
    }

    private fun isActivity(packageName: String, className: String?): Boolean {
        val name = className ?: return false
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
