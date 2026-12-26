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
    private data class Target(val packageName: String, val mode: AppMode, val shownAt: Long)

    private var target by mutableStateOf<Target?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        target = readTarget(intent) ?: return finish()
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            val current = target ?: return@setContent
            val opensToday by produceState<Int?>(null, current) {
                // Count this one too: it is saved when the attempt ends.
                value = altius.database.attempts().countFor(current.packageName, startOfToday()) + 1
            }
            AltiusTheme {
                BackHandler(onBack = ::close)
                key(current.shownAt) {
                    BlockerScreen(
                        appName = appName(current.packageName),
                        mode = current.mode,
                        opensToday = opensToday,
                        onClose = ::close,
                        onContinue = ::continueToApp,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = readTarget(intent) ?: return
    }

    // Resume and pause, not start and stop: an app that opens a second screen
    // pauses this one before its own window appears, so the gate covers it again.
    override fun onResume() {
        super.onResume()
        target?.let { altius.gate.onBlockerVisible(it.packageName) }
    }

    override fun onPause() {
        target?.let { altius.gate.onBlockerHidden(it.packageName) }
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
        target?.let { altius.gate.close(it.packageName, SystemClock.elapsedRealtime()) }
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private fun continueToApp() {
        target?.let { altius.gate.allow(it.packageName) }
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
        val mode = intent.getStringExtra(EXTRA_MODE)?.let { name -> AppMode.entries.firstOrNull { it.name == name } }
        return Target(packageName, mode ?: return null, intent.getLongExtra(EXTRA_SHOWN_AT, 0))
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_SHOWN_AT = "shownAt"

        fun intent(context: Context, packageName: String, mode: AppMode): Intent =
            Intent(context, BlockerActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_PACKAGE, packageName)
                .putExtra(EXTRA_MODE, mode.name)
                .putExtra(EXTRA_SHOWN_AT, SystemClock.elapsedRealtime())
    }
}
