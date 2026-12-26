package io.github.robertflorin15.altius.blocker

import io.github.robertflorin15.altius.core.data.AppMode
import io.github.robertflorin15.altius.core.data.Attempt
import io.github.robertflorin15.altius.core.data.Outcome

/** System screens that open on top of an app without the user leaving it. */
val SYSTEM_SURFACES = setOf(
    "android",
    "com.android.systemui",
    "com.android.intentresolver",
    "com.android.permissioncontroller",
    "com.google.android.permissioncontroller",
    "com.samsung.android.permissioncontroller",
    "com.android.providers.media.module",
    "com.google.android.providers.media.module",
)

/**
 * Decides when to show the pause or block screen, and how each attempt ended.
 * Plain logic, main thread only.
 *
 * An attempt starts when a ruled app is stopped. It ends once: on Close, on
 * Continue, or when another app comes forward. Until then, the screen is shown
 * again whenever the app shows a window while nothing covers it (splash and
 * first-run screens, links, notifications).
 *
 * After "Continue" the app stays allowed until an activity of another app comes
 * forward; keyboards, overlays and [ignoredPackages] do not count as leaving.
 */
class BlockGate(
    private val ignoredPackages: Set<String>,
    private val wallClock: () -> Long,
    private val onAttemptEnded: (Attempt) -> Unit,
) {
    private data class Pending(val packageName: String, val mode: AppMode, val startedAt: Long)

    private var pending: Pending? = null
    private var allowed: String? = null
    private var covering: String? = null
    private var closed: String? = null
    private var closedAt = 0L

    /**
     * Called for every window change. Returns the mode to enforce now, or null.
     *
     * @param isActivity the window is an app screen, not a popup or overlay.
     * @param now a monotonic clock, in milliseconds.
     */
    fun onWindow(packageName: String, isActivity: Boolean, mode: AppMode?, now: Long): AppMode? {
        if (packageName in ignoredPackages) return null
        if (isActivity) {
            if (packageName != allowed) allowed = null
            if (packageName != closed) closed = null
            pending?.let { if (it.packageName != packageName) end(it.packageName, Outcome.CLOSED) }
        }
        if (mode == null || mode == AppMode.ALLOW) return null
        if (packageName == covering) return null
        if (mode == AppMode.PAUSE && packageName == allowed) return null
        // Events still queued from an app the user just closed.
        if (packageName == closed && now - closedAt < CLOSE_GRACE_MS) return null
        if (pending?.packageName != packageName) pending = Pending(packageName, mode, wallClock())
        return mode
    }

    /** The user chose "Continue". */
    fun allow(packageName: String) {
        end(packageName, Outcome.CONTINUED)
        allowed = packageName
    }

    /** The user chose "Close". */
    fun close(packageName: String, now: Long) {
        end(packageName, Outcome.CLOSED)
        closed = packageName
        closedAt = now
    }

    /** The pause or block screen is in front (resumed) or no longer is. */
    fun onBlockerVisible(packageName: String) {
        covering = packageName
    }

    fun onBlockerHidden(packageName: String) {
        if (covering == packageName) covering = null
    }

    private fun end(packageName: String, outcome: Outcome) {
        val attempt = pending?.takeIf { it.packageName == packageName } ?: return
        pending = null
        onAttemptEnded(
            Attempt(
                packageName = attempt.packageName,
                at = attempt.startedAt,
                mode = attempt.mode,
                outcome = outcome,
            ),
        )
    }

    private companion object {
        const val CLOSE_GRACE_MS = 1_000L
    }
}
