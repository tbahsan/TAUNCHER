package io.github.tbahsan.tauncher.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory tally of active notifications per package (opt-in Tier-2 feature,
 * PROJECT.md §2 row 25, §9). Remains empty unless the user explicitly grants
 * Notification Access in system settings.
 */
object NotificationBadgeStore {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    internal fun update(map: Map<String, Int>) {
        _counts.value = map
    }

    fun isListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        val flat = ComponentName(context, TauncherNotificationListener::class.java).flattenToString()
        return enabled.split(':').any { it.equals(flat, ignoreCase = true) }
    }
}

class TauncherNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        recount()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationBadgeStore.update(emptyMap())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        recount()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        recount()
    }

    private fun recount() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val tally = HashMap<String, Int>()
        for (sbn in active) {
            val flags = sbn.notification.flags
            if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
            tally[sbn.packageName] = (tally[sbn.packageName] ?: 0) + 1
        }
        NotificationBadgeStore.update(tally)
    }
}
