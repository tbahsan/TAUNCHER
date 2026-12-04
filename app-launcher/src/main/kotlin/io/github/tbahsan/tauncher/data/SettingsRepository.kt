package io.github.tbahsan.tauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.FontChoice
import io.github.tbahsan.tauncher.theming.GirihPattern
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconSize
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.PrayerMethod
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// One DataStore instance per process, backed by a preferences file.
private val Context.settingsDataStore by preferencesDataStore(name = "launcher_settings")

/** Persists user customization locally. No network, account or analytics. */
class SettingsRepository(private val context: Context) {

    val settings: Flow<LauncherSettings> = context.settingsDataStore.data.map { prefs ->
        LauncherSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { s -> ThemeMode.entries.firstOrNull { it.name == s } }
                ?: ThemeMode.SYSTEM,
            geometryEnabled = prefs[Keys.GEOMETRY_ENABLED] ?: true,
            girihPattern = prefs[Keys.GIRIH_PATTERN]
                ?.let { s -> GirihPattern.entries.firstOrNull { it.name == s } }
                ?: GirihPattern.LATTICE,
            girihWeight = prefs[Keys.GIRIH_WEIGHT]
                ?.let { s -> GirihWeight.entries.firstOrNull { it.name == s } }
                ?: GirihWeight.SUBTLE,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
            drawerGridColumns = (prefs[Keys.DRAWER_GRID_COLUMNS] ?: 5).coerceIn(4, 7),
            dockSize = (prefs[Keys.DOCK_SIZE] ?: 4).coerceIn(3, 5),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            iconShape = prefs[Keys.ICON_SHAPE]
                ?.let { s -> IconShape.entries.firstOrNull { it.name == s } }
                ?: IconShape.Adaptive,
            iconSize = prefs[Keys.ICON_SIZE]
                ?.let { s -> IconSize.entries.firstOrNull { it.name == s } }
                ?: IconSize.MEDIUM,
            clockStyle = prefs[Keys.CLOCK_STYLE]
                ?.let { s -> ClockStyle.entries.firstOrNull { it.name == s } }
                ?: ClockStyle.HERO,
            analogClockStyle = prefs[Keys.ANALOG_CLOCK_STYLE]
                ?.let { s -> AnalogClockStyle.entries.firstOrNull { it.name == s } }
                ?: AnalogClockStyle.INDEX,
            fontChoice = prefs[Keys.FONT_CHOICE]
                ?.let { s -> FontChoice.entries.firstOrNull { it.name == s } }
                ?: FontChoice.SANS,
            customFontPath = prefs[Keys.CUSTOM_FONT_PATH],
            showStatusStrip = prefs[Keys.SHOW_STATUS_STRIP] ?: true,
            showWidgets = prefs[Keys.SHOW_WIDGETS] ?: true,
            widgetSkin = prefs[Keys.WIDGET_SKIN]
                ?.let { s -> WidgetSkin.entries.firstOrNull { it.name == s } }
                ?: WidgetSkin.CRISP,
            widgetBackground = prefs[Keys.WIDGET_BACKGROUND]
                ?.let { s -> WidgetBackground.entries.firstOrNull { it.name == s } }
                ?: WidgetBackground.TRANSPARENT,
            calendarSystem = prefs[Keys.CALENDAR_SYSTEM]
                ?.let { s -> CalendarSystem.entries.firstOrNull { it.name == s } }
                ?: CalendarSystem.GREGORIAN,
            tripleCalendarStrip = prefs[Keys.TRIPLE_CALENDAR_STRIP] ?: false,
            prayerTimesEnabled = prefs[Keys.PRAYER_TIMES_ENABLED] ?: false,
            prayerCityId = prefs[Keys.PRAYER_CITY_ID] ?: "dhaka",
            prayerMethod = prefs[Keys.PRAYER_METHOD]
                ?.let { s -> PrayerMethod.entries.firstOrNull { it.name == s } }
                ?: PrayerMethod.KARACHI,
            hanafiAsr = prefs[Keys.HANAFI_ASR] ?: false,
            wallpaperSource = prefs[Keys.WALLPAPER_SOURCE]
                ?.let { s -> WallpaperSource.entries.firstOrNull { it.name == s } }
                ?: WallpaperSource.BUNDLED_GIRIH,
            wallpaperUri = prefs[Keys.WALLPAPER_URI],
            iconPackPackage = prefs[Keys.ICON_PACK_PACKAGE],
            drawerSort = prefs[Keys.DRAWER_SORT]
                ?.let { s -> DrawerSort.entries.firstOrNull { it.name == s } }
                ?: DrawerSort.ALPHABETICAL,
            showDrawerIndexRail = prefs[Keys.SHOW_DRAWER_INDEX_RAIL] ?: true,
            drawerAutoFocusSearch = prefs[Keys.DRAWER_AUTO_FOCUS_SEARCH] ?: false,
            notificationBadgesEnabled = prefs[Keys.NOTIFICATION_BADGES_ENABLED] ?: false,
            doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION]
                ?.let { s -> DoubleTapAction.entries.firstOrNull { it.name == s } }
                ?: DoubleTapAction.NONE,
            clockTimeFormat = prefs[Keys.CLOCK_TIME_FORMAT]
                ?.let { s -> ClockTimeFormat.entries.firstOrNull { it.name == s } }
                ?: ClockTimeFormat.SYSTEM,
            motionScale = (prefs[Keys.MOTION_SCALE] ?: 1.0f)
                .let { if (it <= 0f) 0f else it.coerceIn(0.5f, 2.0f) },
        )
    }

    /**
     * Write the whole settings object in one transaction — one edit block =
     * one atomic update, no torn reads.
     */
    suspend fun save(settings: LauncherSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.GEOMETRY_ENABLED] = settings.geometryEnabled
            prefs[Keys.GIRIH_PATTERN] = settings.girihPattern.name
            prefs[Keys.GIRIH_WEIGHT] = settings.girihWeight.name
            prefs[Keys.GRID_COLUMNS] = settings.gridColumns.coerceIn(3, 6)
            prefs[Keys.DRAWER_GRID_COLUMNS] = settings.drawerGridColumns.coerceIn(4, 7)
            prefs[Keys.DOCK_SIZE] = settings.dockSize.coerceIn(3, 5)
            prefs[Keys.SHOW_LABELS] = settings.showLabels
            prefs[Keys.ICON_SHAPE] = settings.iconShape.name
            prefs[Keys.ICON_SIZE] = settings.iconSize.name
            prefs[Keys.CLOCK_STYLE] = settings.clockStyle.name
            prefs[Keys.ANALOG_CLOCK_STYLE] = settings.analogClockStyle.name
            prefs[Keys.FONT_CHOICE] = settings.fontChoice.name
            val fontPath = settings.customFontPath
            if (fontPath == null) prefs.remove(Keys.CUSTOM_FONT_PATH) else prefs[Keys.CUSTOM_FONT_PATH] = fontPath
            prefs[Keys.SHOW_STATUS_STRIP] = settings.showStatusStrip
            prefs[Keys.SHOW_WIDGETS] = settings.showWidgets
            prefs[Keys.WIDGET_SKIN] = settings.widgetSkin.name
            prefs[Keys.WIDGET_BACKGROUND] = settings.widgetBackground.name
            prefs[Keys.CALENDAR_SYSTEM] = settings.calendarSystem.name
            prefs[Keys.TRIPLE_CALENDAR_STRIP] = settings.tripleCalendarStrip
            prefs[Keys.PRAYER_TIMES_ENABLED] = settings.prayerTimesEnabled
            prefs[Keys.PRAYER_CITY_ID] = settings.prayerCityId
            prefs[Keys.PRAYER_METHOD] = settings.prayerMethod.name
            prefs[Keys.HANAFI_ASR] = settings.hanafiAsr
            prefs[Keys.WALLPAPER_SOURCE] = settings.wallpaperSource.name
            prefs[Keys.DRAWER_SORT] = settings.drawerSort.name
            prefs[Keys.SHOW_DRAWER_INDEX_RAIL] = settings.showDrawerIndexRail
            prefs[Keys.DRAWER_AUTO_FOCUS_SEARCH] = settings.drawerAutoFocusSearch
            prefs[Keys.NOTIFICATION_BADGES_ENABLED] = settings.notificationBadgesEnabled
            prefs[Keys.DOUBLE_TAP_ACTION] = settings.doubleTapAction.name
            prefs[Keys.CLOCK_TIME_FORMAT] = settings.clockTimeFormat.name
            prefs[Keys.MOTION_SCALE] = settings.motionScale.let { if (it <= 0f) 0f else it.coerceIn(0.5f, 2.0f) }
            val uri = settings.wallpaperUri
            if (uri == null) {
                prefs.remove(Keys.WALLPAPER_URI)
            } else {
                prefs[Keys.WALLPAPER_URI] = uri
            }
            val pack = settings.iconPackPackage
            if (pack == null) {
                prefs.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                prefs[Keys.ICON_PACK_PACKAGE] = pack
            }
        }
    }

    /** Persist the app-private path of the user-installed SAF font and select CUSTOM. */
    suspend fun setCustomFontPath(path: String?) {
        context.settingsDataStore.edit { prefs ->
            if (path == null) {
                prefs.remove(Keys.CUSTOM_FONT_PATH)
                if (prefs[Keys.FONT_CHOICE] == FontChoice.CUSTOM.name) {
                    prefs[Keys.FONT_CHOICE] = FontChoice.SANS.name
                }
            } else {
                prefs[Keys.CUSTOM_FONT_PATH] = path
                prefs[Keys.FONT_CHOICE] = FontChoice.CUSTOM.name
            }
        }
    }

    /** Persist the user's wallpaper photo (Layer 1). Null clears it. */
    suspend fun setWallpaperUri(uri: String?) {
        context.settingsDataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(Keys.WALLPAPER_URI)
                prefs[Keys.WALLPAPER_SOURCE] = WallpaperSource.BUNDLED_GIRIH.name
            } else {
                prefs[Keys.WALLPAPER_URI] = uri
                prefs[Keys.WALLPAPER_SOURCE] = WallpaperSource.USER_PHOTO.name
            }
        }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GEOMETRY_ENABLED = booleanPreferencesKey("geometry_enabled")
        val GIRIH_PATTERN = stringPreferencesKey("girih_pattern")
        val GIRIH_WEIGHT = stringPreferencesKey("girih_weight")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val DRAWER_GRID_COLUMNS = intPreferencesKey("drawer_grid_columns")
        val DOCK_SIZE = intPreferencesKey("dock_size")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val ANALOG_CLOCK_STYLE = stringPreferencesKey("analog_clock_style")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val SHOW_STATUS_STRIP = booleanPreferencesKey("show_status_strip")
        val SHOW_WIDGETS = booleanPreferencesKey("show_widgets")
        val WIDGET_SKIN = stringPreferencesKey("widget_skin")
        val WIDGET_BACKGROUND = stringPreferencesKey("widget_background")
        val CALENDAR_SYSTEM = stringPreferencesKey("calendar_system")
        val TRIPLE_CALENDAR_STRIP = booleanPreferencesKey("triple_calendar_strip")
        val PRAYER_TIMES_ENABLED = booleanPreferencesKey("prayer_times_enabled")
        val PRAYER_CITY_ID = stringPreferencesKey("prayer_city_id")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val HANAFI_ASR = booleanPreferencesKey("hanafi_asr")
        val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val SHOW_DRAWER_INDEX_RAIL = booleanPreferencesKey("show_drawer_index_rail")
        val DRAWER_AUTO_FOCUS_SEARCH = booleanPreferencesKey("drawer_auto_focus_search")
        val NOTIFICATION_BADGES_ENABLED = booleanPreferencesKey("notification_badges_enabled")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val CLOCK_TIME_FORMAT = stringPreferencesKey("clock_time_format")
        val MOTION_SCALE = floatPreferencesKey("motion_scale")
    }
}
