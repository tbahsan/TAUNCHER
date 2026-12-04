package io.github.tbahsan.tauncher.theming

/**
 * The user's customization state — the single source of truth for how the
 * launcher looks. The settings UI and rendered UI both read this object, so
 * they cannot drift apart.
 *
 * Color deliberately is not customizable in the default Monochrome Geometry
 * direction: launcher chrome stays black/white and app icons keep their own
 * original artwork and colors. Shape, density, labels and geometry remain
 * user-controlled.
 */
data class LauncherSettings(
    /** Follow Android by default; Light and Dark are explicit overrides. */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Show the low-contrast eight-point-star / girih-inspired background. */
    val geometryEnabled: Boolean = true,
    /** Number of columns on the home grid. */
    val gridColumns: Int = 4,
    /** The full-screen drawer is denser than the home screen. */
    val drawerGridColumns: Int = 5,
    /** Show app labels under icons on the home screen. */
    val showLabels: Boolean = true,
    /**
     * Slim strip at the top of the home screen: network type + battery
     * percent (the LineageOS-gap differentiators, PROJECT.md §9 — Tier 0/1
     * permissions only). Default ON; toggleable like the girih overlay.
     */
    val showStatusStrip: Boolean = true,
    /**
     * Icon pack applied across the launcher (increment #2, 2026-12-04).
     * Null = Original — the permanent fallback: every app the selected pack
     * has no mapping for keeps its own artwork. Set from the settings
     * sheet; packs are discovered via the standard theme actions.
     */
    val iconPackPackage: String? = null,
    /**
     * Calendar system for the clock, date strip and date-based widgets.
     * Three options (decision 2026-12-04); all computed offline —
     * no permissions, no internet.
     */
    val calendarSystem: CalendarSystem = CalendarSystem.GREGORIAN,
    /**
     * Prayer-times features (widget first; adhan notifications later).
     * Default OFF and hidden — opt-in only, per the same decision:
     * "available for anyone who wants it."
     */
    val prayerTimesEnabled: Boolean = false,
    /** Wallpaper Layer 0/1 source (decision 2026-12-04). */
    val wallpaperSource: WallpaperSource = WallpaperSource.BUNDLED_GIRIH,
    /** Content URI of the user's photo, grant persisted. Null when unused. */
    val wallpaperUri: String? = null,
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
 * wallpaper) is the separate `geometryEnabled` toggle.
 */
enum class WallpaperSource(val label: String) {
    /** Procedural girih lattice drawn in code — no bitmap assets. */
    BUNDLED_GIRIH("Bundled girih"),
    /** The user's own photo, picked via the zero-permission Photo Picker. */
    USER_PHOTO("Your photo"),
}

/** Optional icon masks clip the silhouette only; they never recolor artwork. */
enum class IconShape(val label: String) {
    Adaptive("Original adaptive shape"),
    Circle("Circle"),
    Squircle("Squircle"),
    RoundedSquare("Rounded square"),
    Teardrop("Teardrop"),
}
