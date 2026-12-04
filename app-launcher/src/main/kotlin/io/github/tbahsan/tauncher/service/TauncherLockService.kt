package io.github.tbahsan.tauncher.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Opt-in accessibility service solely for double-tap-to-lock on empty home space
 * (PROJECT.md §9). Window content retrieval is disabled in XML; no events are read.
 */
class TauncherLockService : AccessibilityService() {

    companion object {
        @Volatile
        private var activeRef: WeakReference<TauncherLockService>? = null

        fun lockScreenNow(): Boolean =
            activeRef?.get()?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val flat = ComponentName(context, TauncherLockService::class.java).flattenToString()
            return enabled.split(':').any { it.equals(flat, ignoreCase = true) }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Deliberately unused: zero event or screen inspection.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (activeRef?.get() === this) activeRef = null
        super.onDestroy()
    }
}
