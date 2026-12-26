package io.github.robertflorin15.altius.blocker

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.startOfToday
import io.github.robertflorin15.altius.core.design.AltiusTheme

/** The pause or block screen. Opaque, so the app underneath stops playing. */
class BlockerActivity : ComponentActivity() {
    /** [shownAt] makes every launch a new target, so the countdown starts over. */
    private data class Target(val stop: Stop, val shownAt: Long)

    private var target by mutableStateOf<Target?>(null)
    private var pickingTime by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        target = readTarget(intent) ?: return finish()
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            val current = target ?: return@setContent
            val stop = current.stop
            val opensToday by produceState<Int?>(null, current) {
                // Count this one too: it is saved when the attempt ends.
                value = altius.database.attempts().countFor(stop.packageName, startOfToday()) + 1
            }
            AltiusTheme {
                BackHandler { if (pickingTime) pickingTime = false else close() }
                key(current.shownAt) {
                    BlockerScreen(
                        appName = appName(stop.packageName),
                        stop = stop,
                        opensToday = opensToday,
                        pickingTime = pickingTime,
                        onClose = ::close,
                        onContinue = { pickingTime = true },
                        onPickMinutes = ::continueFor,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = readTarget(intent) ?: return
        pickingTime = false
    }

    // Resume and pause, not start and stop: an app that opens a second screen
    // pauses this one before its own window appears, so the gate covers it again.
    override fun onResume() {
        super.onResume()
        target?.let { altius.gate.onBlockerVisible(it.stop.packageName) }
    }

    override fun onPause() {
        target?.let { altius.gate.onBlockerHidden(it.stop.packageName) }
        super.onPause()
    }

    /**
     * Something else comes on top: Home, another app, or a second screen of the
     * same app. Drop this screen; [BlockGate] decides what it means. Screen off
     * does not call this.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        finish()
    }

    private fun close() {
        target?.let { altius.gate.close(it.stop.packageName, SystemClock.elapsedRealtime()) }
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private fun continueFor(minutes: Int) {
        val packageName = target?.stop?.packageName ?: return
        val app = altius
        app.gate.allow(packageName, minutes, SystemClock.elapsedRealtime())
        app.continued.tryEmit(packageName)
        finish()
    }

    private fun appName(packageName: String): String = try {
        val info = packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        packageManager.getApplicationLabel(info).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    private fun readTarget(intent: Intent): Target? {
        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: return null
        val mode = AppMode.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_MODE) } ?: return null
        val reason = StopReason.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_REASON) } ?: StopReason.RULE
        fun optional(name: String) = intent.getIntExtra(name, -1).takeIf { it >= 0 }
        val stop = Stop(packageName, mode, reason, optional(EXTRA_USED), optional(EXTRA_LIMIT))
        return Target(stop, intent.getLongExtra(EXTRA_SHOWN_AT, 0))
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_REASON = "reason"
        private const val EXTRA_USED = "usedMin"
        private const val EXTRA_LIMIT = "limitMin"
        private const val EXTRA_SHOWN_AT = "shownAt"

        fun intent(context: Context, stop: Stop): Intent =
            Intent(context, BlockerActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_PACKAGE, stop.packageName)
                .putExtra(EXTRA_MODE, stop.mode.name)
                .putExtra(EXTRA_REASON, stop.reason.name)
                .putExtra(EXTRA_USED, stop.usedMin ?: -1)
                .putExtra(EXTRA_LIMIT, stop.limitMin ?: -1)
                .putExtra(EXTRA_SHOWN_AT, SystemClock.elapsedRealtime())
    }
}
