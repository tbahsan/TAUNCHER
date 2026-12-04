package io.github.tbahsan.tauncher.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

/** One launchable app, ready to render. */
data class AppInfo(
    val label: String,
    val packageName: String,
    /** Fully-qualified launch activity — icon packs key on "pkg/class". */
    val activityName: String,
    val icon: Drawable,
    /** Epoch ms when the app was first installed (used by Recent drawer sort). */
    val firstInstallTime: Long = 0L,
)

/**
 * Talks to the system package manager — the same source the default
 * home screen uses to know which apps exist on the device.
 */
class AppRepository(private val context: Context) {

    /** Every app on the device that declares a launcher entry point. */
    fun loadLaunchableApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        return pm.queryIntentActivities(intent, 0)
            .asSequence()
            .map { resolveInfo ->
                val pkg = resolveInfo.activityInfo.packageName
                val installedAt = runCatching {
                    pm.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = pkg,
                    activityName = ComponentNames.fullyQualified(
                        pkg,
                        resolveInfo.activityInfo.name,
                    ),
                    icon = resolveInfo.loadIcon(pm),
                    firstInstallTime = installedAt,
                )
            }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
