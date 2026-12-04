package io.github.tbahsan.tauncher.theming

import kotlin.math.roundToInt

/**
 * Shared motion duration tokens (PROJECT.md §2 row 20, §11).
 *
 * Every Tauncher animation draws from this family scaled by one user
 * multiplier (0.5x–2x). When system "remove animations" / reduce-motion is
 * active, every token collapses to 0 ms — an accessibility floor, never a
 * preference.
 */
object MotionTokens {
    const val DRAWER_MS = 320
    const val PAGE_SNAP_MS = 300
    const val FOLDER_MS = 240
    const val CONTROL_CENTER_MS = 340
    const val ICON_TAP_MS = 260

    /** Compute effective animation duration in milliseconds. */
    fun durationMs(baseMs: Int, scale: Float, reduceMotion: Boolean): Int {
        if (reduceMotion || scale <= 0f || baseMs <= 0) return 0
        val clamped = scale.coerceIn(0.5f, 2.0f)
        // Faster speed multiplier = shorter duration (2x speed → half duration).
        return (baseMs / clamped).roundToInt().coerceAtLeast(1)
    }
}
