package io.github.robertflorin15.altius.rules

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.ResolveInfoFlags
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import io.github.robertflorin15.altius.blocker.protectedPackages

data class InstalledApp(val packageName: String, val label: String, val icon: ImageBitmap)

private const val ICON_PX = 108

/** Apps with a launcher icon that may be ruled. Slow: call off the main thread. */
fun rulableApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val excluded = protectedPackages(context)
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(launcher, ResolveInfoFlags.of(0))
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filterNot { it.packageName in excluded }
        .map {
            InstalledApp(
                packageName = it.packageName,
                label = it.loadLabel(pm).toString(),
                icon = it.loadIcon(pm).toBitmap(ICON_PX, ICON_PX).asImageBitmap(),
            )
        }
        .sortedBy { it.label.lowercase() }
}
