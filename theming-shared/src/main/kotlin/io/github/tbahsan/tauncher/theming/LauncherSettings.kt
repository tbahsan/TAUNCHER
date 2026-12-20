package io.github.tbahsan.tauncher.theming

/**
 * The user's customization state — the single source of truth for how the
 * launcher looks and feels. Every control in the Live Studio, Control Center,
 * and Advanced Settings writes atomically through DataStore.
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
    /** Number of rows on the sparse home grid (4..6). */
    val gridRows: Int = 5,
    /** The full-screen drawer is denser than the home screen (4..7). */
    val drawerGridColumns: Int = 5,
    /** Number of pinned dock slots (3..5). */
    val dockSize: Int = 4,
    /** Show the floating dock at the bottom of the home screen. */
    val showDock: Boolean = true,
    /** Show a compact search pill integrated below/with the dock. */
    val dockSearchBar: Boolean = false,
    /** Show the quiet "All apps" pill above the dock (opt-in; swipe-up always opens drawer). */
    val showAllAppsButton: Boolean = false,
    /** Show app labels under icons on the home screen. */
    val showLabels: Boolean = true,
    /** Icon silhouette mask — clips only, never recolors pixels (§11). */
    val iconShape: IconShape = IconShape.Adaptive,
    /** Icon size scale across home and drawer. */
    val iconSize: IconSize = IconSize.MEDIUM,
    /** Built-in cohesive icon style applied out of the box (v0.4.0). */
    val iconStyle: BuiltInIconStyle = BuiltInIconStyle.ORIGINAL,
    /** External ADW/Nova icon pack package (null = use built-in [iconStyle]). */
    val iconPackPackage: String? = null,
    /** Clock Studio style variant (Editorial / Stacked / Outline / Minimal Split). */
    val clockStyle: ClockStyle = ClockStyle.HERO,
    /** Whether the home clock is shown (also removable directly from the Home grid). */
    val showHomeClock: Boolean = true,
    /** Horizontal alignment of the Home clock content. */
    val clockAlignment: ClockAlignment = ClockAlignment.START,
    /** Visual size scale of the Home clock numerals. */
    val clockScale: ClockSize = ClockSize.MEDIUM,
    /** Show date / triple-calendar / prayer summary line inside Home clock. */
    val showClockDate: Boolean = true,
    /** Show live seconds inside Home clock. */
    val showClockSeconds: Boolean = false,
    /** Analog dial style for the Analog Clock widget (§11). */
    val analogClockStyle: AnalogClockStyle = AnalogClockStyle.INDEX,
    /** Bundled typeface choice for launcher chrome (§11), or SAF user font. */
    val fontChoice: FontChoice = FontChoice.SANS,
    /** App-private path to a user-selected .ttf/.otf font (SAF delegation, §2 row 28). */
    val customFontPath: String? = null,
    /** Slim strip at the top of the home screen: dual-SIM bars + network type + battery %. */
    val showStatusStrip: Boolean = true,
    /** Show dual-SIM network bars & carrier names on the left of the topbar. */
    val showStatusSim: Boolean = true,
    /** Include compact time inside the top status strip. */
    val showStatusClock: Boolean = false,
    /** Include live device-wide ↑↓ network speed inside the top status strip (Tier 0 TrafficStats). */
    val showStatusNetworkSpeed: Boolean = false,
    /** Show the home grid widgets (built-in & system AppWidgets). */
    val showWidgets: Boolean = true,
    /** Drawn-widget ink skin: Match Icons (default), Crisp, Monochrome, Girih, Sketch, or Line. */
    val widgetSkin: WidgetSkin = WidgetSkin.MATCH_ICONS,
    /** Global widget background: Transparent / Off (default opt-out), Soft scrim, or Solid card. */
    val widgetBackground: WidgetBackground = WidgetBackground.TRANSPARENT,
    /** Layout variant for the Triple Calendar widget (Rows / Columns / Lines). */
    val tripleCalendarLayout: TripleCalendarLayout = TripleCalendarLayout.ROWS,
    /** Calendar system for the clock, date strip and date-based widgets. */
    val calendarSystem: CalendarSystem = CalendarSystem.GREGORIAN,
    /** Show Gregorian, Hijri, and Bangla together in the home date strip. */
    val tripleCalendarStrip: Boolean = false,
    /** Prayer-times & Qibla features. Default OFF and hidden — opt-in only. */
    val prayerTimesEnabled: Boolean = false,
    /** Bundled offline city ID for Salah times & Qibla (zero permissions). */
    val prayerCityId: String = "dhaka",
    /** Offline calculation convention for Fajr/Isha twilight angles. */
    val prayerMethod: PrayerMethod = PrayerMethod.KARACHI,
    /** Use Hanafi 2× shadow rule for Asr (default false = 1× shadow). */
    val hanafiAsr: Boolean = false,
    /** Opt-in GPS auto-region for Prayer/Qibla (ACCESS_COARSE_LOCATION). */
    val useGpsForPrayer: Boolean = false,
    /** Wallpaper Layer 0/1 source (decision 2026-12-04). */
    val wallpaperSource: WallpaperSource = WallpaperSource.BUNDLED_GIRIH,
    /** Content URI of the user's photo, grant persisted. Null when unused. */
    val wallpaperUri: String? = null,
    /** Auto-apply subtle top/bottom contrast scrim when a user photo wallpaper is active. */
    val autoWallpaperScrim: Boolean = true,
    /** Sync user photo wallpaper to lock screen when picked (WallpaperManager FLAG_LOCK). */
    val syncLockWallpaper: Boolean = false,
    /** Enable Android 14+ backdrop blur + frosted monochrome glass overlays. */
    val frostedGlass: Boolean = true,
    /** Opt-in Material You dynamic accent colors (off by default; monochrome+girih remains default). */
    val materialYouEnabled: Boolean = false,
    /** Drawer sort mode (A–Z, Recent install, or Local Most-used). */
    val drawerSort: DrawerSort = DrawerSort.ALPHABETICAL,
    /** Show the A–Z scrubber rail in the alphabetical app drawer (§2 row 16). */
    val showDrawerIndexRail: Boolean = true,
    /** Auto-focus the search bar when opening the app drawer. */
    val drawerAutoFocusSearch: Boolean = false,
    /** Search bar placement in App Drawer (Top / Bottom / Hidden). */
    val drawerSearchPlacement: SearchPlacement = SearchPlacement.TOP,
    /** Show smart category chips & recent/suggested row in App Drawer. */
    val drawerSmartFeatures: Boolean = true,
    /** Show notification badges on icons (opt-in NotificationListenerService). */
    val notificationBadgesEnabled: Boolean = false,
    /** Badge visual style (Count / Dot / Pill). */
    val badgeStyle: BadgeStyle = BadgeStyle.COUNT,
    /** Show latest notification snippet inside the anchored long-press popover. */
    val showNotificationPreview: Boolean = true,
    /** Swipe-down anywhere on home action. */
    val swipeDownAction: SwipeDownAction = SwipeDownAction.CONTROL_CENTER,
    /** Double-tap empty home space action (opt-in; Lock screen uses AccessibilityService). */
    val doubleTapAction: DoubleTapAction = DoubleTapAction.NONE,
    /** Phase 3: vertical swipe-up action on dock and home-grid app icons. */
    val iconSwipeAction: IconSwipeAction = IconSwipeAction.POPUP,
    /** Phase 3: opt-in category-grouped sections inside the app drawer. */
    val drawerCategoryGroups: Boolean = false,
    /** Phase 4: opt-in one-handed layout shift for large screens. */
    val oneHandedMode: Boolean = false,
    /** Phase 4: opt-in high-contrast boost for Control Center surfaces. */
    val controlCenterContrastMode: Boolean = false,
    /** Clock format: follow Android 12h/24h setting, or force 24h / 12h. */
    val clockTimeFormat: ClockTimeFormat = ClockTimeFormat.SYSTEM,
    /** Global motion speed multiplier (0.5f..2.0f, or 0f for off; §2 row 20). */
    val motionScale: Float = 1.0f,
    /** Per-surface motion effects (§2 row 20). */
    val drawerEffect: DrawerMotionEffect = DrawerMotionEffect.SLIDE,
    val pageEffect: PageMotionEffect = PageMotionEffect.SPRING,
    val folderEffect: FolderMotionEffect = FolderMotionEffect.SCALE,
    val controlCenterEffect: DrawerMotionEffect = DrawerMotionEffect.SLIDE,
    val iconTapEffect: TapMotionEffect = TapMotionEffect.BOUNCE,
    /** Subtle micro-haptics on drag lift, A–Z scrub, folder merge, and toggles. */
    val hapticsEnabled: Boolean = true,
    /** Whether the 30-second first-run welcome flow has been completed. */
    val onboardingCompleted: Boolean = false,
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** Seven built-in cohesive icon languages + Original (§2 rows 14, 17, 18, 24). */
enum class BuiltInIconStyle(val label: String, val isMonochromeChrome: Boolean, val hasColorAccent: Boolean) {
    ORIGINAL("Original", false, true),
    MONOCHROME("Monochrome", true, false),
    GIRIH("Girih", true, false),
    GIRIH_COLOR("Girih · Color", false, true),
    SKETCH("Sketch", true, false),
    SKETCH_COLOR("Sketch · Color", false, true),
    LINE("Line", true, false),
    LINE_COLOR("Line · Color", false, true),
}

enum class CalendarSystem(val label: String) {
    GREGORIAN("Gregorian"),
    HIJRI("Hijri (Islamic)"),
    BANGLA("Bangla"),
}

enum class TripleCalendarLayout(val label: String) {
    ROWS("Rows"),
    COLUMNS("Columns"),
    LINES("Lines"),
}

enum class WallpaperSource(val label: String) {
    BUNDLED_GIRIH("Bundled girih"),
    USER_PHOTO("Your photo"),
}

enum class GirihPattern(val label: String) {
    LATTICE("Lattice"),
    ZELLIJ("Zellij"),
    KHATAM("Khatam"),
    MIHRAB("Mihrab"),
}

enum class GirihWeight(val label: String, val alpha: Float) {
    OFF("Off", 0f),
    SUBTLE("Subtle", DesignTokens.GeometryOpacity),
    BOLD("Bold", 0.14f),
}

enum class IconShape(val label: String) {
    Adaptive("Original"),
    Circle("Circle"),
    Squircle("Squircle"),
    RoundedSquare("Rounded"),
    Teardrop("Teardrop"),
}

enum class IconSize(val label: String, val homeDp: Int, val drawerDp: Int) {
    SMALL("Small", 42, 38),
    MEDIUM("Medium", 48, 44),
    LARGE("Large", 56, 50),
}

enum class ClockStyle(val label: String) {
    HERO("Editorial"),
    MONO("Stacked"),
    HALO("Outline"),
    PLATE("Split"),
}

enum class ClockAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
}

enum class ClockSize(val label: String) {
    COMPACT("Compact"),
    MEDIUM("Medium"),
    LARGE("Large"),
}

enum class FontChoice(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
    CUSTOM("Your font"),
}

enum class AnalogClockStyle(val label: String) {
    INDEX("Index"),
    NUMERALS("Numerals"),
    GIRIH("Girih"),
    ARC("Arc"),
}

enum class WidgetSkin(val label: String) {
    MATCH_ICONS("Match icons"),
    CRISP("Crisp"),
    MONOCHROME("Monochrome"),
    GIRIH("Girih"),
    SKETCH_MATCH("Sketch"),
    LINE("Line"),
}

enum class WidgetBackground(val label: String) {
    TRANSPARENT("Off (No bg)"),
    SOFT_SCRIM("Soft scrim"),
    SOLID_CARD("Solid card"),
}

enum class WidgetBgOverride(val label: String) {
    INHERIT("Inherit"),
    TRANSPARENT("No bg"),
    SOFT_SCRIM("Soft"),
    SOLID_CARD("Solid"),
}

enum class BuiltInWidgetKind(val label: String, val defaultCols: Int, val defaultRows: Int) {
    HERO_CLOCK("Home clock", 4, 1),
    ANALOG_CLOCK("Analog clock", 4, 1),
    TRIPLE_CALENDAR("Triple calendar", 4, 1),
    MOON_SUN("Moon & sun", 4, 1),
    BATTERY("Battery", 2, 1),
    PRAYER_QIBLA("Prayer & Qibla", 4, 1),
    WEATHER("Weather", 4, 2),
    AGENDA("Agenda", 4, 2),
    SEARCH_BAR("Search", 4, 1),
    QUICK_NOTE("Quick note", 2, 1),
    MEDIA("Media", 4, 1),
    PHOTOS("Photos", 2, 2),
}

enum class PrayerMethod(val label: String, val fajrAngle: Double, val ishaAngle: Double, val ishaAfterMaghribMinutes: Int? = null) {
    KARACHI("Karachi / BD", 18.0, 18.0),
    MWL("MWL", 18.0, 17.0),
    ISNA("ISNA", 15.0, 15.0),
    UMM_AL_QURA("Umm al-Qura", 18.5, 0.0, ishaAfterMaghribMinutes = 90),
}

enum class DrawerSort(val label: String) {
    ALPHABETICAL("A–Z"),
    RECENT_INSTALL("Recent"),
    MOST_USED("Most used"),
}

enum class SearchPlacement(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom"),
    NONE("Hidden"),
}

enum class SwipeDownAction(val label: String) {
    NONE("Off"),
    CONTROL_CENTER("Control center"),
    NOTIFICATION_SHADE("Notifications"),
    DRAWER_SEARCH("App search"),
}

enum class DoubleTapAction(val label: String) {
    NONE("Off"),
    LOCK_SCREEN("Lock screen"),
    OPEN_DRAWER("Open drawer"),
    CONTROL_CENTER("Control center"),
    NOTIFICATION_SHADE("Notifications"),
    DRAWER_SEARCH("App search"),
    SETTINGS("Settings"),
}

enum class IconSwipeAction(val label: String) {
    NONE("Off"),
    POPUP("Quick menu"),
    APP_INFO("App info"),
}

enum class ClockTimeFormat(val label: String) {
    SYSTEM("System"),
    H24("24-hour"),
    H12("12-hour"),
}

enum class BadgeStyle(val label: String) {
    COUNT("Count"),
    DOT("Dot"),
    PILL("Pill"),
}

enum class DrawerMotionEffect(val label: String) {
    SLIDE("Slide"),
    FADE("Fade"),
    NONE("None"),
}

enum class PageMotionEffect(val label: String) {
    SMOOTH("Smooth"),
    SPRING("Spring"),
}

enum class FolderMotionEffect(val label: String) {
    SCALE("Scale"),
    FADE("Fade"),
}

enum class TapMotionEffect(val label: String) {
    BOUNCE("Bounce"),
    RIPPLE("Ripple"),
}
