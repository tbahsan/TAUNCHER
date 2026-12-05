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

data class NotificationPreview(
    val title: String,
    val text: String,
)

/**
 * In-memory tally + latest preview of active notifications per package (opt-in Tier-2 feature,
 * PROJECT.md §2 row 25, §9). Remains empty unless the user explicitly grants Notification Access.
 */
object NotificationBadgeStore {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    private val _previews = MutableStateFlow<Map<String, NotificationPreview>>(emptyMap())
    val previews: StateFlow<Map<String, NotificationPreview>> = _previews.asStateFlow()

    internal fun update(map: Map<String, Int>, prevMap: Map<String, NotificationPreview> = emptyMap()) {
        _counts.value = map
        _previews.value = prevMap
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
        NotificationBadgeStore.update(emptyMap(), emptyMap())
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
        val previews = HashMap<String, NotificationPreview>()
        for (sbn in active) {
            val flags = sbn.notification.flags
            if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
            val pkg = sbn.packageName
            tally[pkg] = (tally[pkg] ?: 0) + 1
            if (pkg !in previews) {
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isNotEmpty() || text.isNotEmpty()) {
                    previews[pkg] = NotificationPreview(title, text)
                }
            }
        }
        NotificationBadgeStore.update(tally, previews)
    }
}
