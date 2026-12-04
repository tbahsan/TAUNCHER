package io.github.tbahsan.tauncher.theming

/**
 * The user's customization state — the single source of truth for how the
 * launcher looks. The settings UI and rendered UI both read this object, so
 * they cannot drift apart.
 *
 * Color deliberately is not customizable in the default Monochrome Geometry
 * direction: launcher chrome stays black/white and app icons keep their own
 * original artwork and colors. Shape, density, labels, typography, clock
 * style, motion, and geometry remain user-controlled.
 */
data class LauncherSettings(
    /** Follow Android by default; Light and Dark are explicit overrides. */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Show the low-contrast girih-inspired background overlay. */
    val geometryEnabled: Boolean = true,
    /** Procedural girih pattern style (PROJECT.md §2 row 15, §11). */
    val girihPattern: GirihPattern = GirihPattern.LATTICE,
    /** Visual weight of the girih overlay: Off / Subtle / Bold. */
    val girihWeight: GirihWeight = GirihWeight.SUBTLE,
    /** Number of columns on the home grid (3..6). */
    val gridColumns: Int = 4,
    /** The full-screen drawer is denser than the home screen (4..7). */
    val drawerGridColumns: Int = 5,
    /** Number of pinned dock slots (3..5). */
    val dockSize: Int = 4,
    /** Show app labels under icons on the home screen. */
    val showLabels: Boolean = true,
    /** Icon silhouette mask — clips only, never recolors pixels (§11). */
    val iconShape: IconShape = IconShape.Adaptive,
    /** Icon size scale across home and drawer. */
    val iconSize: IconSize = IconSize.MEDIUM,
    /** Clock Studio style variant (2 normal + 2 statement, §11). */
    val clockStyle: ClockStyle = ClockStyle.HERO,
    /** Bundled typeface choice for launcher chrome (§11). */
    val fontChoice: FontChoice = FontChoice.SANS,
    /**
     * Slim strip at the top of the home screen: network type + battery
     * percent (the LineageOS-gap differentiators, PROJECT.md §9 — Tier 0/1
     * permissions only). Default ON; toggleable like the girih overlay.
     */
    val showStatusStrip: Boolean = true,
    /**
     * Icon pack applied across the launcher (increment #2, 2026-12-04).
     * Null = Original — the permanent fallback: every app the selected pack
     * has no mapping for keeps its own artwork.
     */
    val iconPackPackage: String? = null,
    /**
     * Calendar system for the clock, date strip and date-based widgets.
     * Three options (decision 2026-12-04); all computed offline —
     * no permissions, no internet.
     */
    val calendarSystem: CalendarSystem = CalendarSystem.GREGORIAN,
    /** Show Gregorian, Hijri, and Bangla together in the home date strip. */
    val tripleCalendarStrip: Boolean = false,
    /**
     * Prayer-times & Qibla features. Default OFF and hidden — opt-in only,
     * per PROJECT.md §2 row 13: "available for anyone who wants it."
     */
    val prayerTimesEnabled: Boolean = false,
    /** Bundled offline city ID for Salah times & Qibla (zero permissions). */
    val prayerCityId: String = "dhaka",
    /** Wallpaper Layer 0/1 source (decision 2026-12-04). */
    val wallpaperSource: WallpaperSource = WallpaperSource.BUNDLED_GIRIH,
    /** Content URI of the user's photo, grant persisted. Null when unused. */
    val wallpaperUri: String? = null,
    /** Drawer sort mode (A–Z or recently installed). */
    val drawerSort: DrawerSort = DrawerSort.ALPHABETICAL,
    /** Global motion speed multiplier (0.5f..2.0f, or 0f for off; §2 row 20). */
    val motionScale: Float = 1.0f,
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** Three calendar systems, user-selectable. All offline (bundled tables/algorithms). */
enum class CalendarSystem(val label: String) {
    GREGORIAN("Gregorian"),
    HIJRI("Hijri (Islamic)"),
    BANGLA("Bangla"),
}

/**
 * Wallpaper Layer 0/1 sources. Layer 2 (the girih overlay on top of any
 * wallpaper) is controlled by `geometryEnabled` + `girihPattern` + `girihWeight`.
 */
enum class WallpaperSource(val label: String) {
    /** Procedural girih lattice drawn in code — no bitmap assets. */
    BUNDLED_GIRIH("Bundled girih"),
    /** The user's own photo, picked via the zero-permission Photo Picker. */
    USER_PHOTO("Your photo"),
}

/** Four procedural geometric tile styles (PROJECT.md §2 row 15, §11). */
enum class GirihPattern(val label: String) {
    LATTICE("Lattice"),
    ZELLIJ("Zellij"),
    KHATAM("Khatam"),
    MIHRAB("Mihrab"),
}

/** Overlay contrast weight — always stays below content contrast (§11). */
enum class GirihWeight(val label: String, val alpha: Float) {
    OFF("Off", 0f),
    SUBTLE("Subtle", DesignTokens.GeometryOpacity),
    BOLD("Bold", 0.14f),
}

/** Optional icon masks clip the silhouette only; they never recolor artwork. */
enum class IconShape(val label: String) {
    Adaptive("Original"),
    Circle("Circle"),
    Squircle("Squircle"),
    RoundedSquare("Rounded"),
    Teardrop("Teardrop"),
}

/** Icon sizing presets for home and drawer density (§2 row 16). */
enum class IconSize(val label: String, val homeDp: Int, val drawerDp: Int) {
    SMALL("Small", 42, 38),
    MEDIUM("Medium", 48, 44),
    LARGE("Large", 56, 50),
}

/** Clock Studio variants: 2 normal (Hero, Mono) + 2 statement (Halo, Plate). */
enum class ClockStyle(val label: String) {
    HERO("Hero"),
    MONO("Mono"),
    HALO("Halo"),
    PLATE("Plate"),
}

/** Bundled open typefaces (system font families, zero network). */
enum class FontChoice(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
}

/** Drawer sorting options (§2 row 16). */
enum class DrawerSort(val label: String) {
    ALPHABETICAL("A–Z"),
    RECENT_INSTALL("Recent"),
}
