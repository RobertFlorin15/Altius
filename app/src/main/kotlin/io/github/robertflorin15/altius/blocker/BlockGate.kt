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
 * first-run screens, links, notifications). Popups count only while the app is
 * in front.
 *
 * "Continue" lasts for the minutes picked on "How long?", and ends early when the
 * user leaves the app or locks the phone: every new visit is stopped again.
 * [ignoredPackages], keyboards and overlays do not count as leaving. A block
 * ignores "Continue".
 */
class BlockGate(
    private val ignoredPackages: Set<String>,
    private val wallClock: () -> Long,
    private val onAttemptEnded: (Attempt) -> Unit,
) {
    private data class Pending(val packageName: String, val mode: AppMode, val startedAt: Long)

    private data class Allowance(val packageName: String, val until: Long)

    private var front: String? = null
    private var pending: Pending? = null
    private var allowance: Allowance? = null
    private var covering: String? = null
    private var closed: String? = null
    private var closedAt = 0L

    /**
     * Called for every window change, and when a time limit runs out. Returns the
     * mode to enforce now, or null.
     *
     * @param isActivity the window is an app screen, not a popup or overlay.
     * @param now a monotonic clock, in milliseconds.
     */
    fun onWindow(packageName: String, isActivity: Boolean, mode: AppMode?, now: Long): AppMode? {
        if (packageName in ignoredPackages) return null
        if (isActivity) {
            front = packageName
            if (packageName != allowance?.packageName) allowance = null
            if (packageName != closed) closed = null
            pending?.let { if (it.packageName != packageName) end(it.packageName, Outcome.CLOSED) }
        } else if (front != null && packageName != front) {
            // A popup of an app that is not in front, such as one that trails the Home gesture.
            return null
        }
        if (mode == null || mode == AppMode.ALLOW) return null
        if (packageName == covering) return null
        if (mode == AppMode.PAUSE && millisLeft(packageName, now) > 0) return null
        // Events still queued from an app the user just closed.
        if (packageName == closed && now - closedAt < CLOSE_GRACE_MS) return null
        val open = pending?.takeIf { it.packageName == packageName }
        pending = open?.copy(mode = mode) ?: Pending(packageName, mode, wallClock())
        return mode
    }

    /** The user continued for [minutes]. */
    fun allow(packageName: String, minutes: Int, now: Long) {
        end(packageName, Outcome.CONTINUED, minutes)
        allowance = Allowance(packageName, now + minutes * 60_000L)
    }

    /** Coming back after the screen was off is a new visit. */
    fun onScreenOff() {
        allowance = null
    }

    /** How long "Continue" still lasts, in milliseconds, or 0. */
    fun millisLeft(packageName: String, now: Long): Long {
        val current = allowance?.takeIf { it.packageName == packageName } ?: return 0L
        return (current.until - now).coerceAtLeast(0L)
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

    private fun end(packageName: String, outcome: Outcome, chosenMin: Int? = null) {
        val attempt = pending?.takeIf { it.packageName == packageName } ?: return
        pending = null
        onAttemptEnded(
            Attempt(
                packageName = attempt.packageName,
                at = attempt.startedAt,
                mode = attempt.mode,
                outcome = outcome,
                chosenMin = chosenMin,
            ),
        )
    }

    private companion object {
        const val CLOSE_GRACE_MS = 1_000L
    }
}
