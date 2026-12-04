package io.github.tbahsan.tauncher.data

import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import java.security.MessageDigest

/** A user-created folder of apps shown in the home folders bar. */
data class HomeFolder(
    val id: String,
    val name: String,
    val packages: List<String>,
)

/**
 * Persisted home-layout state: home grid order, pinned dock apps, hidden apps,
 * home folders, optional privacy-screen PIN hash, built-in widget stack,
 * per-widget background overrides, and hosted system AppWidget IDs.
 * Pure data — golden-testable (PROJECT.md §12 G6 discipline).
 */
data class HomeLayout(
    val custom: Boolean,
    val order: List<String>,
    val dock: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    /** SHA-256 hash of optional 4–6 digit privacy PIN for hidden apps (null = no PIN). */
    val hiddenPinHash: String? = null,
    /** User-created home folders. */
    val folders: List<HomeFolder> = emptyList(),
    /** Ordered built-in widget stack (up to 4 cards, §2 row 26). */
    val widgetStack: List<String> = DEFAULT_WIDGET_STACK,
    /** Per-widget background override keyed by BuiltInWidgetKind.name (§2 row 26). */
    val widgetBgOverrides: Map<String, WidgetBgOverride> = emptyMap(),
    /** System AppWidgetHost IDs pinned to the home widget area. */
    val hostWidgetIds: List<Int> = emptyList(),
) {
    companion object {
        val DEFAULT_WIDGET_STACK: List<String> = listOf(
            BuiltInWidgetKind.TRIPLE_CALENDAR.name,
            BuiltInWidgetKind.ANALOG_CLOCK.name,
            BuiltInWidgetKind.MOON_SUN.name,
            BuiltInWidgetKind.BATTERY.name,
        )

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

    /** Toggle a built-in widget in or out of the stack (1..4 cards). */
    fun toggleStackWidget(stack: List<String>, kindName: String): List<String> {
        return if (kindName in stack) {
            if (stack.size <= 1) stack else stack.filterNot { it == kindName }
        } else {
            (stack + kindName).takeLast(4)
        }
    }

    /** Cycle per-widget background override: Inherit -> None -> Soft -> Solid. */
    fun cycleBgOverride(current: WidgetBgOverride?): WidgetBgOverride = when (current ?: WidgetBgOverride.INHERIT) {
        WidgetBgOverride.INHERIT -> WidgetBgOverride.TRANSPARENT
        WidgetBgOverride.TRANSPARENT -> WidgetBgOverride.SOFT_SCRIM
        WidgetBgOverride.SOFT_SCRIM -> WidgetBgOverride.SOLID_CARD
        WidgetBgOverride.SOLID_CARD -> WidgetBgOverride.INHERIT
    }

    fun encodeOverrides(map: Map<String, WidgetBgOverride>): String =
        map.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value.name}" }

    fun decodeOverrides(raw: String?): Map<String, WidgetBgOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, WidgetBgOverride>()
        for (line in raw.split('\n')) {
            val eq = line.indexOf('=')
            if (eq <= 0) continue
            val k = line.substring(0, eq)
            val v = WidgetBgOverride.entries.firstOrNull { it.name == line.substring(eq + 1) } ?: continue
            if (v != WidgetBgOverride.INHERIT) out[k] = v
        }
        return out
    }

    fun encodeIntList(ids: List<Int>): String = ids.joinToString(",")

    fun decodeIntList(raw: String?): List<Int> =
        raw?.split(',')?.mapNotNull { it.trim().toIntOrNull() }?.distinct() ?: emptyList()

    fun createFolder(folders: List<HomeFolder>, name: String, pkg: String): List<HomeFolder> {
        val cleanName = name.trim().replace('\t', ' ').replace('\n', ' ').ifEmpty { "Folder" }
        val id = "f_${folders.size + 1}_${cleanName.hashCode().toUInt()}"
        return folders + HomeFolder(id = id, name = cleanName, packages = listOf(pkg))
    }

    fun addToFolder(folders: List<HomeFolder>, folderId: String, pkg: String): List<HomeFolder> =
        folders.map { f ->
            if (f.id == folderId && pkg !in f.packages) f.copy(packages = f.packages + pkg) else f
        }

    fun removeFromFolder(folders: List<HomeFolder>, folderId: String, pkg: String): List<HomeFolder> =
        folders.mapNotNull { f ->
            if (f.id != folderId) {
                f
            } else {
                val next = f.packages.filterNot { it == pkg }
                if (next.isEmpty()) null else f.copy(packages = next)
            }
        }

    fun renameFolder(folders: List<HomeFolder>, folderId: String, newName: String): List<HomeFolder> {
        val clean = newName.trim().replace('\t', ' ').replace('\n', ' ')
        if (clean.isEmpty()) return folders
        return folders.map { f -> if (f.id == folderId) f.copy(name = clean) else f }
    }

    fun encodeFolders(folders: List<HomeFolder>): String =
        folders.joinToString("\n") { f ->
            val safeName = f.name.replace('\t', ' ').replace('\n', ' ')
            "${f.id}\t$safeName\t${f.packages.joinToString(",")}"
        }

    fun decodeFolders(raw: String?): List<HomeFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 3) return@mapNotNull null
            val id = parts[0].trim()
            val name = parts[1].trim()
            val pkgs = parts[2].split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (id.isEmpty() || name.isEmpty() || pkgs.isEmpty()) null else HomeFolder(id, name, pkgs)
        }
    }
}
