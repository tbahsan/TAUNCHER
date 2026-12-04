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
    /** Analog dial style for the Analog Clock widget (§11). */
    val analogClockStyle: AnalogClockStyle = AnalogClockStyle.INDEX,
    /** Bundled typeface choice for launcher chrome (§11), or SAF user font. */
    val fontChoice: FontChoice = FontChoice.SANS,
    /** App-private path to a user-selected .ttf/.otf font (SAF delegation, §2 row 28). */
    val customFontPath: String? = null,
    /**
     * Slim strip at the top of the home screen: network type + battery
     * percent (the LineageOS-gap differentiators, PROJECT.md §9 — Tier 0/1
     * permissions only). Default ON; toggleable like the girih overlay.
     */
    val showStatusStrip: Boolean = true,
    /** Show the Tauncher widget stack / shelf on page 0 (§2 rows 21–26). */
    val showWidgets: Boolean = true,
    /** Drawn-widget ink skin: Crisp (default) or Sketch match (§2 row 21). */
    val widgetSkin: WidgetSkin = WidgetSkin.CRISP,
    /** Global widget background: Transparent (default), Soft scrim, or Solid card (§2 row 23). */
    val widgetBackground: WidgetBackground = WidgetBackground.TRANSPARENT,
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
    /** Offline calculation convention for Fajr/Isha twilight angles. */
    val prayerMethod: PrayerMethod = PrayerMethod.KARACHI,
    /** Use Hanafi 2× shadow rule for Asr (default false = 1× shadow). */
    val hanafiAsr: Boolean = false,
    /** Wallpaper Layer 0/1 source (decision 2026-12-04). */
    val wallpaperSource: WallpaperSource = WallpaperSource.BUNDLED_GIRIH,
    /** Content URI of the user's photo, grant persisted. Null when unused. */
    val wallpaperUri: String? = null,
    /** Drawer sort mode (A–Z or recently installed). */
    val drawerSort: DrawerSort = DrawerSort.ALPHABETICAL,
    /** Show the A–Z scrubber rail in the alphabetical app drawer (§2 row 16). */
    val showDrawerIndexRail: Boolean = true,
    /** Auto-focus the search bar when opening the app drawer. */
    val drawerAutoFocusSearch: Boolean = false,
    /** Show notification count dots on icons (opt-in NotificationListenerService, §2 row 25). */
    val notificationBadgesEnabled: Boolean = false,
    /** Double-tap empty home space action (opt-in; Lock screen uses AccessibilityService). */
    val doubleTapAction: DoubleTapAction = DoubleTapAction.NONE,
    /** Clock format: follow Android 12h/24h setting, or force 24h / 12h. */
    val clockTimeFormat: ClockTimeFormat = ClockTimeFormat.SYSTEM,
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

/** Bundled open typefaces plus optional user-installed SAF font (§2 row 28). */
enum class FontChoice(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
    CUSTOM("Your font"),
}

/** Analog clock dial variants (2 normal + 2 statement, §11). */
enum class AnalogClockStyle(val label: String) {
    INDEX("Index"),
    NUMERALS("Numerals"),
    GIRIH("Girih"),
    ARC("Arc"),
}

/** Drawn-widget ink skin (§2 row 21). */
enum class WidgetSkin(val label: String) {
    CRISP("Crisp"),
    SKETCH_MATCH("Sketch"),
}

/** Widget background mode (§2 row 23). Transparent is the default. */
enum class WidgetBackground(val label: String) {
    TRANSPARENT("Transparent"),
    SOFT_SCRIM("Soft scrim"),
    SOLID_CARD("Solid card"),
}

/** Per-widget background override (§2 row 26). */
enum class WidgetBgOverride(val label: String) {
    INHERIT("Inherit"),
    TRANSPARENT("None"),
    SOFT_SCRIM("Soft"),
    SOLID_CARD("Solid"),
}

/** Built-in Tauncher widget cards available in the widget stack/shelf. */
enum class BuiltInWidgetKind(val label: String) {
    ANALOG_CLOCK("Analog clock"),
    TRIPLE_CALENDAR("Triple calendar"),
    MOON_SUN("Moon & sun"),
    BATTERY("Battery"),
    PRAYER_QIBLA("Prayer & Qibla"),
}

/** Offline Salah calculation methods (§11). */
enum class PrayerMethod(val label: String, val fajrAngle: Double, val ishaAngle: Double, val ishaAfterMaghribMinutes: Int? = null) {
    KARACHI("Karachi / BD", 18.0, 18.0),
    MWL("MWL", 18.0, 17.0),
    ISNA("ISNA", 15.0, 15.0),
    UMM_AL_QURA("Umm al-Qura", 18.5, 0.0, ishaAfterMaghribMinutes = 90),
}

/** Drawer sorting options (§2 row 16). */
enum class DrawerSort(val label: String) {
    ALPHABETICAL("A–Z"),
    RECENT_INSTALL("Recent"),
}

/** Double-tap empty home space actions (opt-in, default NONE). */
enum class DoubleTapAction(val label: String) {
    NONE("Off"),
    LOCK_SCREEN("Lock screen"),
    OPEN_DRAWER("Open drawer"),
    CONTROL_CENTER("Control center"),
    SETTINGS("Settings"),
}

/** 12h/24h digital clock format preference. */
enum class ClockTimeFormat(val label: String) {
    SYSTEM("System"),
    H24("24-hour"),
    H12("12-hour"),
}
