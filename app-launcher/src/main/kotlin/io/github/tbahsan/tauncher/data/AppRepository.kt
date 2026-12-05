package io.github.tbahsan.tauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable

/** Coarse smart drawer category derived from Android's ApplicationInfo.category (zero permissions). */
enum class AppCategory {
    ALL,
    COMMUNICATION,
    MEDIA,
    PRODUCTIVITY,
    GAMES,
    UTILITIES,
}

/** One launchable app, ready to render. */
data class AppInfo(
    val label: String,
    val packageName: String,
    /** Fully-qualified launch activity — icon packs key on "pkg/class". */
    val activityName: String,
    val icon: Drawable,
    /** Epoch ms when the app was first installed (used by Recent drawer sort). */
    val firstInstallTime: Long = 0L,
    val category: AppCategory = AppCategory.UTILITIES,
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
                val pkgInfo = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
                val installedAt = pkgInfo?.firstInstallTime ?: 0L
                val appInfo = resolveInfo.activityInfo.applicationInfo
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = pkg,
                    activityName = ComponentNames.fullyQualified(
                        pkg,
                        resolveInfo.activityInfo.name,
                    ),
                    icon = resolveInfo.loadIcon(pm),
                    firstInstallTime = installedAt,
                    category = mapCategory(appInfo),
                )
            }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun mapCategory(appInfo: ApplicationInfo?): AppCategory {
        if (appInfo == null) return AppCategory.UTILITIES
        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE,
            -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ApplicationInfo.CATEGORY_NEWS,
            -> AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            else -> AppCategory.UTILITIES
        }
    }
}
