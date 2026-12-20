package io.github.tbahsan.tauncher.data

import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToLong

/** A user-created folder of apps (on the home grid or in the dock). */
data class HomeFolder(
    val id: String,
    val name: String,
    val packages: List<String>,
)

/** Kind of item occupying one or more cells on a sparse home grid page. */
enum class PlacementKind {
    APP,
    FOLDER,
    BUILT_IN_WIDGET,
    HOST_WIDGET,
}

/**
 * One item placed at explicit `(page, col, row)` coordinates with size `(spanCols × spanRows)`.
 * Pure Kotlin — golden-testable on the JVM.
 */
data class GridPlacement(
    val id: String,
    val kind: PlacementKind,
    val key: String, // packageName, folderId, BuiltInWidgetKind.name, or appWidgetId.toString()
    val page: Int,
    val col: Int,
    val row: Int,
    val spanCols: Int = 1,
    val spanRows: Int = 1,
)

/** Dock slot entry: either a single app package or a folder ID (`folder:<id>`). */
object DockSlotCodec {
    const val FOLDER_PREFIX = "folder:"
    fun isFolder(slotKey: String): Boolean = slotKey.startsWith(FOLDER_PREFIX)
    fun folderId(slotKey: String): String = slotKey.removePrefix(FOLDER_PREFIX)
    fun folderSlot(folderId: String): String = "$FOLDER_PREFIX$folderId"
}

/**
 * Persisted home-layout state: sparse home grid placements, legacy fallback order,
 * pinned dock (apps or dock folders), hidden apps, home/dock folders, privacy PIN hash,
 * widget overrides, per-app custom labels/icons, local launch counts, and quick note.
 */
data class HomeLayout(
    val custom: Boolean,
    val order: List<String>,
    val dock: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    /** SHA-256 hash of optional 4–6 digit privacy PIN for hidden apps (null = no PIN). */
    val hiddenPinHash: String? = null,
    /** User-created folders (home grid & dock). */
    val folders: List<HomeFolder> = emptyList(),
    /** Ordered built-in widget stack (legacy compatibility). */
    val widgetStack: List<String> = DEFAULT_WIDGET_STACK,
    /** Per-widget background override keyed by BuiltInWidgetKind.name or placement ID. */
    val widgetBgOverrides: Map<String, WidgetBgOverride> = emptyMap(),
    /** Per-widget skin override (Crisp vs Sketch). */
    val widgetSkinOverrides: Map<String, WidgetSkin> = emptyMap(),
    /** System AppWidgetHost IDs pinned to the home widget area. */
    val hostWidgetIds: List<Int> = emptyList(),
    /** Sparse home grid placements across pages (v0.4.0+). */
    val placements: List<GridPlacement> = emptyList(),
    /** Number of home pages (min 2, expandable in Edit Mode). */
    val pageCount: Int = 2,
    /** Per-app custom label overrides (packageName -> custom label). */
    val customLabels: Map<String, String> = emptyMap(),
    /** Per-app custom icon overrides (packageName -> "packPkg:drawableName" or "builtin:STYLE"). */
    val customIcons: Map<String, String> = emptyMap(),
    /** Local tap counts for Most-Used drawer sort (zero permissions). */
    val launchCounts: Map<String, Int> = emptyMap(),
    /** Local Quick Note widget text. */
    val quickNote: String = "",
    /** User-selected Photo Picker URIs keyed by widget placement ID (zero permissions). */
    val photoWidgetUris: Map<String, String> = emptyMap(),
    /** Phase 3: user web shortcuts (name + URL). Seeded with [WebShortcut.DEFAULTS] on first run. */
    val webShortcuts: List<WebShortcut> = WebShortcut.DEFAULTS,
    /** Phase 3+4: recent drawer search queries, most recent first (capped at 8). */
    val recentSearches: List<String> = emptyList(),
    /** Phase 3: per-app category overrides (packageName -> AppCategory), winning over system category. */
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
) {
    companion object {
        val DEFAULT_WIDGET_STACK: List<String> = listOf(
            BuiltInWidgetKind.TRIPLE_CALENDAR.name,
            BuiltInWidgetKind.ANALOG_CLOCK.name,
            BuiltInWidgetKind.MOON_SUN.name,
            BuiltInWidgetKind.BATTERY.name,
        )

        /** Default curated placements when migrating or starting fresh. */
        val DEFAULT_WIDGET_PLACEMENTS: List<GridPlacement> = listOf(
            GridPlacement(
                id = "w_cal_0",
                kind = PlacementKind.BUILT_IN_WIDGET,
                key = BuiltInWidgetKind.TRIPLE_CALENDAR.name,
                page = 0,
                col = 0,
                row = 0,
                spanCols = 4,
                spanRows = 1,
            ),
        )

        /** Factory state: sparse curated Page 0 + auto-seeded dock. */
        val AUTO = HomeLayout(custom = false, order = emptyList())
    }
}

/**
 * Pure functions for sparse home grid placement, folder creation/merge,
 * dock slots, drawer sorting, PIN hashing, and inline search quick-math.
 */
object HomeOrderLogic {

    /**
     * Legacy helper kept intact for backwards compatibility and unit tests:
     * resolves linear home app list when sparse placements are not used.
     */
    fun <T> resolve(apps: List<T>, layout: HomeLayout, keyOf: (T) -> String): List<T> {
        val visible = apps.filter { keyOf(it) !in layout.hidden }
        if (!layout.custom) return visible
        val byKey = visible.associateBy(keyOf)
        return layout.order.mapNotNull { byKey[it] }
    }

    /**
     * Resolve the pinned dock keys up to [dockSize].
     * Supports both app package names and `folder:<id>` dock folder tokens.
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

    fun pinToDock(dock: List<String>, key: String, maxSlots: Int = 5): List<String> {
        val cap = maxSlots.coerceIn(3, 5)
        if (key in dock) return dock.take(cap)
        val next = dock + key
        return if (next.size <= cap) next else next.takeLast(cap)
    }

    fun unpinFromDock(dock: List<String>, key: String): List<String> = dock.filterNot { it == key }

    fun moveDockSlot(dock: List<String>, key: String, toIndex: Int): List<String> =
        moveKey(dock, key, toIndex)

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
        keyOf: ((T) -> String)? = null,
        launchCounts: Map<String, Int> = emptyMap(),
    ): List<T> = when (sort) {
        DrawerSort.ALPHABETICAL -> apps.sortedBy { labelOf(it).lowercase() }
        DrawerSort.RECENT_INSTALL -> apps.sortedWith(
            compareByDescending<T> { installTimeOf(it) }.thenBy { labelOf(it).lowercase() },
        )
        DrawerSort.MOST_USED -> apps.sortedWith(
            compareByDescending<T> { keyOf?.let { k -> launchCounts[k(it)] ?: 0 } ?: 0 }
                .thenBy { labelOf(it).lowercase() },
        )
    }

    // --- Sparse Grid Placement Engine ---

    /** Check whether a candidate `(page, col, row, spanCols, spanRows)` fits within the grid and doesn't overlap others. */
    fun canPlace(
        placements: List<GridPlacement>,
        page: Int,
        col: Int,
        row: Int,
        spanCols: Int,
        spanRows: Int,
        gridCols: Int,
        gridRows: Int,
        ignoreId: String? = null,
    ): Boolean {
        if (page < 0 || col < 0 || row < 0) return false
        if (spanCols < 1 || spanRows < 1) return false
        if (col + spanCols > gridCols || row + spanRows > gridRows) return false

        for (other in placements) {
            if (other.id == ignoreId || other.page != page) continue
            val overlapX = col < other.col + other.spanCols && col + spanCols > other.col
            val overlapY = row < other.row + other.spanRows && row + spanRows > other.row
            if (overlapX && overlapY) return false
        }
        return true
    }

    /** Find the first free `(page, col, row)` slot across existing pages (or returns `(pageCount, 0, 0)`). */
    fun findFirstFreeSlot(
        placements: List<GridPlacement>,
        spanCols: Int,
        spanRows: Int,
        gridCols: Int,
        gridRows: Int,
        pageCount: Int,
        startPage: Int = 0,
    ): Triple<Int, Int, Int> {
        val w = spanCols.coerceIn(1, gridCols)
        val h = spanRows.coerceIn(1, gridRows)
        for (p in startPage.coerceAtLeast(0) until maxOf(pageCount, 1)) {
            for (r in 0..(gridRows - h)) {
                for (c in 0..(gridCols - w)) {
                    if (canPlace(placements, p, c, r, w, h, gridCols, gridRows)) {
                        return Triple(p, c, r)
                    }
                }
            }
        }
        return Triple(maxOf(pageCount, 1), 0, 0)
    }

    /**
     * Move an existing placement to `(targetPage, targetCol, targetRow)` if free;
     * swaps 1×1 items, or relocates colliding 1×1 apps when dragging a widget anywhere.
     */
    fun movePlacement(
        placements: List<GridPlacement>,
        id: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        gridCols: Int,
        gridRows: Int,
    ): List<GridPlacement> {
        val moving = placements.firstOrNull { it.id == id } ?: return placements
        val clampedCol = targetCol.coerceIn(0, (gridCols - moving.spanCols).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (gridRows - moving.spanRows).coerceAtLeast(0))
        if (canPlace(placements, targetPage, clampedCol, clampedRow, moving.spanCols, moving.spanRows, gridCols, gridRows, ignoreId = id)) {
            return placements.map {
                if (it.id == id) it.copy(page = targetPage, col = clampedCol, row = clampedRow) else it
            }
        }
        // If 1x1 item dropped onto another 1x1 item explicitly for move (non-folder caller), swap them.
        if (moving.spanCols == 1 && moving.spanRows == 1) {
            val occupant = placements.firstOrNull {
                it.id != id && it.page == targetPage && it.spanCols == 1 && it.spanRows == 1 &&
                    it.col == clampedCol && it.row == clampedRow
            }
            if (occupant != null) {
                return placements.map {
                    when (it.id) {
                        id -> it.copy(page = targetPage, col = clampedCol, row = clampedRow)
                        occupant.id -> it.copy(page = moving.page, col = moving.col, row = moving.row)
                        else -> it
                    }
                }
            }
        }
        // If dragging a widget onto cells occupied only by 1x1 apps, shift those apps to nearest free slots.
        if (moving.kind == PlacementKind.BUILT_IN_WIDGET || moving.kind == PlacementKind.HOST_WIDGET) {
            val colliding = placements.filter { other ->
                other.id != id && other.page == targetPage &&
                    clampedCol < other.col + other.spanCols && clampedCol + moving.spanCols > other.col &&
                    clampedRow < other.row + other.spanRows && clampedRow + moving.spanRows > other.row
            }
            if (colliding.isNotEmpty() && colliding.all { it.kind == PlacementKind.APP && it.spanCols == 1 && it.spanRows == 1 }) {
                val maxPages = maxOf(placements.maxOfOrNull { it.page } ?: 0, targetPage) + 2
                val collidingIds = colliding.map { it.id }.toSet()
                val working = placements.filterNot { it.id in collidingIds }.map {
                    if (it.id == id) it.copy(page = targetPage, col = clampedCol, row = clampedRow) else it
                }.toMutableList()
                for (appItem in colliding) {
                    val (fp, fc, fr) = findFirstFreeSlot(working, 1, 1, gridCols, gridRows, maxPages, startPage = targetPage)
                    if (fp >= maxPages) return placements
                    working += appItem.copy(page = fp, col = fc, row = fr)
                }
                return working
            }
        }
        return placements
    }

    /** Resize a widget placement (clamped to grid bounds) if the new span doesn't collide; shifts left/up if needed at right/bottom edge. */
    fun resizePlacement(
        placements: List<GridPlacement>,
        id: String,
        newSpanCols: Int,
        newSpanRows: Int,
        gridCols: Int,
        gridRows: Int,
    ): List<GridPlacement> {
        val target = placements.firstOrNull { it.id == id } ?: return placements
        val w = newSpanCols.coerceIn(1, gridCols)
        val h = newSpanRows.coerceIn(1, gridRows)
        val c = target.col.coerceIn(0, (gridCols - w).coerceAtLeast(0))
        val r = target.row.coerceIn(0, (gridRows - h).coerceAtLeast(0))
        return resizePlacementFromEdge(placements, id, c, r, w, h, gridCols, gridRows)
    }

    /** Resize from any edge handle (changing col/row as well as spanCols/spanRows). */
    fun resizePlacementFromEdge(
        placements: List<GridPlacement>,
        id: String,
        newCol: Int,
        newRow: Int,
        newSpanCols: Int,
        newSpanRows: Int,
        gridCols: Int,
        gridRows: Int,
    ): List<GridPlacement> {
        val target = placements.firstOrNull { it.id == id } ?: return placements
        val w = newSpanCols.coerceIn(1, gridCols)
        val h = newSpanRows.coerceIn(1, gridRows)
        val c = newCol.coerceIn(0, (gridCols - w).coerceAtLeast(0))
        val r = newRow.coerceIn(0, (gridRows - h).coerceAtLeast(0))
        if (!canPlace(placements, target.page, c, r, w, h, gridCols, gridRows, ignoreId = id)) {
            return placements
        }
        return placements.map {
            if (it.id == id) it.copy(col = c, row = r, spanCols = w, spanRows = h) else it
        }
    }

    /** Build clean curated Page 0 placements (Movable Home Clock + Triple Calendar + up to 4 essential apps on bottom row). */
    fun seedCuratedHome(
        availablePackages: List<String>,
        gridCols: Int = 4,
        gridRows: Int = 5,
    ): List<GridPlacement> {
        val out = mutableListOf<GridPlacement>()
        out += GridPlacement(
            id = "w_clock_0",
            kind = PlacementKind.BUILT_IN_WIDGET,
            key = BuiltInWidgetKind.HERO_CLOCK.name,
            page = 0,
            col = 0,
            row = 0,
            spanCols = gridCols.coerceAtLeast(2),
            spanRows = 1,
        )
        out += GridPlacement(
            id = "w_cal_0",
            kind = PlacementKind.BUILT_IN_WIDGET,
            key = BuiltInWidgetKind.TRIPLE_CALENDAR.name,
            page = 0,
            col = 0,
            row = 1,
            spanCols = gridCols.coerceAtLeast(2),
            spanRows = 1,
        )
        val rowForApps = (gridRows - 1).coerceAtLeast(2)
        val picks = availablePackages.take(gridCols.coerceAtMost(4))
        picks.forEachIndexed { idx, pkg ->
            out += GridPlacement(
                id = "app_$pkg",
                kind = PlacementKind.APP,
                key = pkg,
                page = 0,
                col = idx,
                row = rowForApps,
                spanCols = 1,
                spanRows = 1,
            )
        }
        return out
    }

    /**
     * Inline arithmetic quick-calc & unit conversion for the drawer search bar
     * (e.g. "24*15", "10 km to mi", "30 c to f", "5 kg to lb", "2 gb to mb").
     * Pure Kotlin, no eval/reflection. Returns formatted string or null if input doesn't match.
     */
    fun evaluateQuickMath(query: String): String? {
        evaluateQuickUnit(query)?.let { return it }
        val clean = query.trim().replace("×", "*").replace("÷", "/").replace(" ", "")
        if (clean.length < 3) return null
        if (!clean.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null
        if (!clean.all { it.isDigit() || it in "+-*/.()" }) return null
        return runCatching {
            val value = ExprParser(clean).parse()
            if (value.isNaN() || value.isInfinite()) return null
            formatQuickNum(value)
        }.getOrNull()
    }

    private fun evaluateQuickUnit(query: String): String? {
        val m = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in)\s+([a-zA-Z°]+)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(query) ?: return null
        val v = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = normUnit(m.groupValues[2])
        val to = normUnit(m.groupValues[3])
        if (from == to) return null

        val converted: Double? = when {
            from in LENGTH_TO_M && to in LENGTH_TO_M -> v * LENGTH_TO_M.getValue(from) / LENGTH_TO_M.getValue(to)
            from in MASS_TO_G && to in MASS_TO_G -> v * MASS_TO_G.getValue(from) / MASS_TO_G.getValue(to)
            from in DATA_TO_KB && to in DATA_TO_KB -> v * DATA_TO_KB.getValue(from) / DATA_TO_KB.getValue(to)
            from == "c" && to == "f" -> v * 9.0 / 5.0 + 32.0
            from == "f" && to == "c" -> (v - 32.0) * 5.0 / 9.0
            from == "c" && to == "k" -> v + 273.15
            from == "k" && to == "c" -> v - 273.15
            else -> null
        }
        return converted?.let { "${formatQuickNum(it)} $to" }
    }

    private fun normUnit(raw: String): String = when (raw.lowercase().trimStart('°')) {
        "km", "kilometer", "kilometers" -> "km"
        "m", "meter", "meters" -> "m"
        "cm" -> "cm"
        "mm" -> "mm"
        "mi", "mile", "miles" -> "mi"
        "ft", "foot", "feet" -> "ft"
        "in", "inch", "inches" -> "in"
        "kg", "kilogram", "kilograms" -> "kg"
        "g", "gram", "grams" -> "g"
        "lb", "lbs", "pound", "pounds" -> "lb"
        "oz", "ounce", "ounces" -> "oz"
        "c", "celsius" -> "c"
        "f", "fahrenheit" -> "f"
        "k", "kelvin" -> "k"
        "gb" -> "gb"
        "mb" -> "mb"
        "kb" -> "kb"
        "tb" -> "tb"
        else -> raw.lowercase()
    }

    private fun formatQuickNum(value: Double): String {
        val rounded = value.roundToLong()
        return if (abs(value - rounded.toDouble()) < 1e-9) {
            rounded.toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    private val LENGTH_TO_M = mapOf(
        "mm" to 0.001,
        "cm" to 0.01,
        "m" to 1.0,
        "km" to 1000.0,
        "in" to 0.0254,
        "ft" to 0.3048,
        "mi" to 1609.344,
    )

    private val MASS_TO_G = mapOf(
        "g" to 1.0,
        "kg" to 1000.0,
        "oz" to 28.349523125,
        "lb" to 453.59237,
    )

    private val DATA_TO_KB = mapOf(
        "kb" to 1.0,
        "mb" to 1024.0,
        "gb" to 1024.0 * 1024.0,
        "tb" to 1024.0 * 1024.0 * 1024.0,
    )

    private class ExprParser(private val s: String) {
        private var pos = 0

        fun parse(): Double {
            val v = parseExpr()
            if (pos != s.length) throw IllegalArgumentException("Trailing char")
            return v
        }

        private fun parseExpr(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> break
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Divide by zero")
                        x /= d
                    }
                    else -> break
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val x = parseExpr()
                if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("Missing )")
                pos++
                return x
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            return s.substring(start, pos).toDouble()
        }
    }

    // --- Serialization helpers ---

    fun encode(order: List<String>): String = order.joinToString("\n")

    fun decode(raw: String?): List<String> =
        raw?.split('\n')?.filter { it.isNotEmpty() } ?: emptyList()

    fun seed(currentKeys: List<String>, transform: (List<String>) -> List<String>): HomeLayout =
        HomeLayout(custom = true, order = transform(currentKeys))

    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("tauncher-privacy-pin:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean =
        storedHash != null && hashPin(pin) == storedHash

    fun toggleStackWidget(stack: List<String>, kindName: String): List<String> {
        return if (kindName in stack) {
            if (stack.size <= 1) stack else stack.filterNot { it == kindName }
        } else {
            (stack + kindName).takeLast(4)
        }
    }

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

    fun encodeSkinOverrides(map: Map<String, WidgetSkin>): String =
        map.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value.name}" }

    fun decodeSkinOverrides(raw: String?): Map<String, WidgetSkin> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, WidgetSkin>()
        for (line in raw.split('\n')) {
            val eq = line.indexOf('=')
            if (eq <= 0) continue
            val k = line.substring(0, eq)
            val v = WidgetSkin.entries.firstOrNull { it.name == line.substring(eq + 1) } ?: continue
            out[k] = v
        }
        return out
    }

    fun encodePlacements(items: List<GridPlacement>): String =
        items.joinToString("\n") { p ->
            val safeId = p.id.replace('\t', ' ').replace('\n', ' ')
            val safeKey = p.key.replace('\t', ' ').replace('\n', ' ')
            "$safeId\t${p.kind.name}\t$safeKey\t${p.page}\t${p.col}\t${p.row}\t${p.spanCols}\t${p.spanRows}"
        }

    fun decodePlacements(raw: String?): List<GridPlacement> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 8) return@mapNotNull null
            val id = parts[0].trim()
            val kind = PlacementKind.entries.firstOrNull { it.name == parts[1].trim() } ?: return@mapNotNull null
            val key = parts[2].trim()
            val page = parts[3].toIntOrNull() ?: return@mapNotNull null
            val col = parts[4].toIntOrNull() ?: return@mapNotNull null
            val row = parts[5].toIntOrNull() ?: return@mapNotNull null
            val spanCols = (parts[6].toIntOrNull() ?: 1).coerceAtLeast(1)
            val spanRows = (parts[7].toIntOrNull() ?: 1).coerceAtLeast(1)
            if (id.isEmpty() || key.isEmpty()) null else GridPlacement(id, kind, key, page, col, row, spanCols, spanRows)
        }
    }

    fun encodeStringMap(map: Map<String, String>): String =
        map.entries.sortedBy { it.key }.joinToString("\n") { (k, v) ->
            val sk = k.replace('\t', ' ').replace('\n', ' ')
            val sv = v.replace('\t', ' ').replace('\n', ' ')
            "$sk\t$sv"
        }

    fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (line in raw.split('\n')) {
            val tab = line.indexOf('\t')
            if (tab <= 0) continue
            val k = line.substring(0, tab)
            val v = line.substring(tab + 1)
            if (k.isNotEmpty() && v.isNotEmpty()) out[k] = v
        }
        return out
    }

    fun encodeIntMap(map: Map<String, Int>): String =
        map.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value}" }

    fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, Int>()
        for (line in raw.split('\n')) {
            val eq = line.indexOf('=')
            if (eq <= 0) continue
            val k = line.substring(0, eq)
            val v = line.substring(eq + 1).toIntOrNull() ?: continue
            if (v > 0) out[k] = v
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

    fun createFolderWithPackages(folders: List<HomeFolder>, name: String, pkgs: List<String>): Pair<List<HomeFolder>, HomeFolder> {
        val cleanName = name.trim().replace('\t', ' ').replace('\n', ' ').ifEmpty { "Folder" }
        val distinctPkgs = pkgs.distinct().filter { it.isNotEmpty() }
        val id = "f_${System.nanoTime().toUInt()}_${cleanName.hashCode().toUInt()}"
        val folder = HomeFolder(id = id, name = cleanName, packages = distinctPkgs)
        return (folders + folder) to folder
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

    fun reorderFolderApps(folders: List<HomeFolder>, folderId: String, fromIndex: Int, toIndex: Int): List<HomeFolder> =
        folders.map { f ->
            if (f.id != folderId || fromIndex !in f.packages.indices || toIndex !in f.packages.indices || fromIndex == toIndex) {
                f
            } else {
                val mutable = f.packages.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                f.copy(packages = mutable)
            }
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

    // --- Web shortcuts (Phase 3): id \t name \t url \t createdAt, one per line ---

    fun encodeWebShortcuts(items: List<WebShortcut>): String =
        items.joinToString("\n") { s ->
            val safeName = s.name.replace('\t', ' ').replace('\n', ' ')
            val safeUrl = s.url.replace('\t', ' ').replace('\n', ' ')
            "${s.id}\t$safeName\t$safeUrl\t${s.createdAt}"
        }

    fun decodeWebShortcuts(raw: String?): List<WebShortcut> {
        if (raw == null) return WebShortcut.DEFAULTS
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 3) return@mapNotNull null
            val id = parts[0].trim()
            val name = parts[1].trim()
            val url = parts[2].trim()
            val createdAt = parts.getOrNull(3)?.toLongOrNull() ?: 0L
            if (id.isEmpty() || name.isEmpty() || url.isEmpty()) null
            else WebShortcut(id, name, url, createdAt)
        }
    }

    /** Encode recent searches for persistence. */
    fun encodeRecentSearches(searches: List<String>): String =
        searches.map { it.trim().replace('\n', ' ') }.filter { it.isNotEmpty() }.take(MAX_RECENT_SEARCHES).joinToString("\n")

    /** Decode recent searches from persisted string. */
    fun decodeRecentSearches(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_RECENT_SEARCHES)
    }

    /** Prepend a recent search (deduped, trimmed, capped at [MAX_RECENT_SEARCHES]). */
    fun pushRecentSearch(current: List<String>, query: String): List<String> {
        val clean = query.trim().replace('\n', ' ')
        if (clean.isEmpty()) return current
        return (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) })
            .take(MAX_RECENT_SEARCHES)
    }

    const val MAX_RECENT_SEARCHES = 8

    // --- Category overrides (Phase 3): pkg -> AppCategory.name ---

    fun encodeCategoryOverrides(map: Map<String, AppCategory>): String =
        encodeStringMap(
            map.filterValues { it != AppCategory.ALL }.mapValues { it.value.name },
        )

    fun decodeCategoryOverrides(raw: String?): Map<String, AppCategory> =
        decodeStringMap(raw).mapNotNull { (pkg, catName) ->
            val cat = AppCategory.entries.firstOrNull { it.name == catName && it != AppCategory.ALL }
            if (cat == null) null else pkg to cat
        }.toMap()
}
