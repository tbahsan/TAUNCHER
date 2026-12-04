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
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    activityName = ComponentNames.fullyQualified(
                        resolveInfo.activityInfo.packageName,
                        resolveInfo.activityInfo.name,
                    ),
                    icon = resolveInfo.loadIcon(pm),
                )
            }
            .distinctBy { it.packageName }
            // During development our own app also declares CATEGORY_LAUNCHER,
            // so filter ourselves out of the list.
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
