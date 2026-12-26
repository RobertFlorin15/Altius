package io.github.robertflorin15.altius.blocker

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.ResolveInfoFlags
import android.provider.Settings
import android.telecom.TelecomManager

/**
 * Apps Altius never pauses or blocks: the home screen (Close goes there), the
 * phone (emergency calls), Settings (the user can always turn Altius off) and
 * Altius itself.
 */
fun protectedPackages(context: Context): Set<String> = buildSet {
    val pm = context.packageManager
    add(context.packageName)
    pm.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
        ResolveInfoFlags.of(0),
    ).forEach { add(it.activityInfo.packageName) }
    pm.resolveActivity(Intent(Settings.ACTION_SETTINGS), ResolveInfoFlags.of(0))
        ?.let { add(it.activityInfo.packageName) }
    context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let(::add)
}
