package io.github.tbahsan.tauncher.data

import io.github.tbahsan.tauncher.theming.DrawerSort
import java.security.MessageDigest

/**
 * Persisted home-layout state: home grid order, pinned dock apps, hidden apps,
 * and optional privacy-screen PIN hash. Pure data — golden-testable
 * (PROJECT.md §12 G6 discipline).
 */
data class HomeLayout(
    val custom: Boolean,
    val order: List<String>,
    val dock: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    /** SHA-256 hash of optional 4-digit privacy PIN for hidden apps (null = no PIN). */
    val hiddenPinHash: String? = null,
) {
    companion object {
        /** Factory state: alphabetical home, auto-seeded dock, nothing hidden. */
        val AUTO = HomeLayout(custom = false, order = emptyList())
    }
}

/**
 * Every decision the home grid, dock, and drawer make about ordering,
 * visibility, sorting, and PIN hashing, as pure functions: no Android imports,
 * no DataStore, no Compose.
 */
object HomeOrderLogic {

    /**
     * Resolve the apps to render on the home grid.
     * Hidden apps are always excluded.
     * AUTO: visible apps in input (alphabetical) order.
     * CUSTOM: exactly the listed keys, in stored order — stale/hidden keys skipped.
     */
    fun <T> resolve(apps: List<T>, layout: HomeLayout, keyOf: (T) -> String): List<T> {
        val visible = apps.filter { keyOf(it) !in layout.hidden }
        if (!layout.custom) return visible
        val byKey = visible.associateBy(keyOf)
        return layout.order.mapNotNull { byKey[it] }
    }

    /**
     * Resolve the pinned dock apps up to [dockSize].
     * When the user has not pinned any dock apps yet, auto-seeds with the
     * first [dockSize] visible apps so the dock is useful out of the box.
     */
    fun <T> resolveDock(
        apps: List<T>,
        layout: HomeLayout,
        dockSize: Int,
        keyOf: (T) -> String,
    ): List<T> {
        val limit = dockSize.coerceIn(3, 5)
        val visible = apps.filter { keyOf(it) !in layout.hidden }
        if (layout.dock.isEmpty()) return visible.take(limit)
        val byKey = visible.associateBy(keyOf)
        return layout.dock.mapNotNull { byKey[it] }.take(limit)
    }

    /** Pin an app to the dock (idempotent; capped at [maxSlots]). */
    fun pinToDock(dock: List<String>, key: String, maxSlots: Int = 5): List<String> {
        val cap = maxSlots.coerceIn(3, 5)
        if (key in dock) return dock.take(cap)
        val next = dock + key
        return if (next.size <= cap) next else next.takeLast(cap)
    }

    fun unpinFromDock(dock: List<String>, key: String): List<String> = dock.filterNot { it == key }

    /** Drag & drop move: remove [key], insert at [toIndex] (clamped). */
    fun moveKey(order: List<String>, key: String, toIndex: Int): List<String> {
        val from = order.indexOf(key)
        if (from < 0) return order
        val target = toIndex.coerceIn(0, order.size - 1)
        if (target == from) return order
        val mutable = order.toMutableList()
        mutable.removeAt(from)
        mutable.add(target, key)
        return mutable
    }

    fun removeFrom(order: List<String>, key: String): List<String> = order.filterNot { it == key }

    /** Append if absent; idempotent. */
    fun addTo(order: List<String>, key: String): List<String> =
        if (key in order) order else order + key

    fun hideApp(hidden: Set<String>, key: String): Set<String> = hidden + key

    fun unhideApp(hidden: Set<String>, key: String): Set<String> = hidden - key

    /** Sort drawer apps per user preference (pure, deterministic tie-break by label). */
    fun <T> sortDrawer(
        apps: List<T>,
        sort: DrawerSort,
        labelOf: (T) -> String,
        installTimeOf: (T) -> Long,
    ): List<T> = when (sort) {
        DrawerSort.ALPHABETICAL -> apps.sortedBy { labelOf(it).lowercase() }
        DrawerSort.RECENT_INSTALL -> apps.sortedWith(
            compareByDescending<T> { installTimeOf(it) }.thenBy { labelOf(it).lowercase() },
        )
    }

    fun encode(order: List<String>): String = order.joinToString("\n")

    fun decode(raw: String?): List<String> =
        raw?.split('\n')?.filter { it.isNotEmpty() } ?: emptyList()

    fun seed(currentKeys: List<String>, transform: (List<String>) -> List<String>): HomeLayout =
        HomeLayout(custom = true, order = transform(currentKeys))

    /**
     * Local SHA-256 hash for the hidden-apps privacy PIN.
     * Honesty note (PROJECT.md §11): this is a privacy screen for passing
     * eyes, NOT a cryptographic security boundary.
     */
    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("tauncher-privacy-pin:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean =
        storedHash != null && hashPin(pin) == storedHash
}
