package io.github.tbahsan.tauncher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Process

/** One app-supplied shortcut (manifest/dynamic/pinned), queried only when Tauncher is default Home. */
data class AppShortcutItem(
    val id: String,
    val label: String,
    val info: ShortcutInfo,
)

object ShortcutHelper {

    fun loadShortcuts(context: Context, packageName: String, maxCount: Int = 4): List<AppShortcutItem> =
        runCatching {
            val la = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
            if (!la.hasShortcutHostPermission()) return emptyList()
            val query = LauncherApps.ShortcutQuery()
                .setPackage(packageName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            la.getShortcuts(query, Process.myUserHandle())
                .orEmpty()
                .filter { it.isEnabled }
                .take(maxCount)
                .mapNotNull { info ->
                    val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim()
                    if (label.isNullOrEmpty()) null else AppShortcutItem(info.id, label, info)
                }
        }.getOrDefault(emptyList())

    fun launchShortcut(context: Context, item: AppShortcutItem): Boolean =
        runCatching {
            val la = context.getSystemService(LauncherApps::class.java) ?: return false
            la.startShortcut(item.info, null, null)
            true
        }.getOrDefault(false)
}
