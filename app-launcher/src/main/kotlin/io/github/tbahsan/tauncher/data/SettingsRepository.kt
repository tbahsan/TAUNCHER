package io.github.tbahsan.tauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.BadgeStyle
import io.github.tbahsan.tauncher.theming.BuiltInIconStyle
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockAlignment
import io.github.tbahsan.tauncher.theming.ClockSize
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.DrawerMotionEffect
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.FolderMotionEffect
import io.github.tbahsan.tauncher.theming.FontChoice
import io.github.tbahsan.tauncher.theming.GirihPattern
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconSize
import io.github.tbahsan.tauncher.theming.IconSwipeAction
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.PageMotionEffect
import io.github.tbahsan.tauncher.theming.PrayerMethod
import io.github.tbahsan.tauncher.theming.SearchPlacement
import io.github.tbahsan.tauncher.theming.SwipeDownAction
import io.github.tbahsan.tauncher.theming.TapMotionEffect
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.TripleCalendarLayout
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "launcher_settings")

/** Persists user customization locally. No network, account or analytics. */
class SettingsRepository(private val context: Context) {

    val settings: Flow<LauncherSettings> = context.settingsDataStore.data.map { prefs ->
        LauncherSettings(
            themeMode = enumPref(prefs[Keys.THEME_MODE], ThemeMode.entries, ThemeMode.SYSTEM),
            geometryEnabled = prefs[Keys.GEOMETRY_ENABLED] ?: true,
            girihPattern = enumPref(prefs[Keys.GIRIH_PATTERN], GirihPattern.entries, GirihPattern.LATTICE),
            girihWeight = enumPref(prefs[Keys.GIRIH_WEIGHT], GirihWeight.entries, GirihWeight.SUBTLE),
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
            gridRows = (prefs[Keys.GRID_ROWS] ?: 5).coerceIn(4, 6),
            drawerGridColumns = (prefs[Keys.DRAWER_GRID_COLUMNS] ?: 5).coerceIn(4, 7),
            dockSize = (prefs[Keys.DOCK_SIZE] ?: 4).coerceIn(3, 5),
            showDock = prefs[Keys.SHOW_DOCK] ?: true,
            dockSearchBar = prefs[Keys.DOCK_SEARCH_BAR] ?: false,
            showAllAppsButton = prefs[Keys.SHOW_ALL_APPS_BUTTON] ?: false,
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            iconShape = enumPref(prefs[Keys.ICON_SHAPE], IconShape.entries, IconShape.Adaptive),
            iconSize = enumPref(prefs[Keys.ICON_SIZE], IconSize.entries, IconSize.MEDIUM),
            iconStyle = enumPref(prefs[Keys.ICON_STYLE], BuiltInIconStyle.entries, BuiltInIconStyle.ORIGINAL),
            iconPackPackage = prefs[Keys.ICON_PACK_PACKAGE],
            clockStyle = enumPref(prefs[Keys.CLOCK_STYLE], ClockStyle.entries, ClockStyle.HERO),
            showHomeClock = prefs[Keys.SHOW_HOME_CLOCK] ?: true,
            clockAlignment = enumPref(prefs[Keys.CLOCK_ALIGNMENT], ClockAlignment.entries, ClockAlignment.START),
            clockScale = enumPref(prefs[Keys.CLOCK_SCALE], ClockSize.entries, ClockSize.MEDIUM),
            showClockDate = prefs[Keys.SHOW_CLOCK_DATE] ?: true,
            showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: false,
            analogClockStyle = enumPref(prefs[Keys.ANALOG_CLOCK_STYLE], AnalogClockStyle.entries, AnalogClockStyle.INDEX),
            fontChoice = enumPref(prefs[Keys.FONT_CHOICE], FontChoice.entries, FontChoice.SANS),
            customFontPath = prefs[Keys.CUSTOM_FONT_PATH],
            showStatusStrip = prefs[Keys.SHOW_STATUS_STRIP] ?: true,
            showStatusSim = prefs[Keys.SHOW_STATUS_SIM] ?: true,
            showStatusClock = prefs[Keys.SHOW_STATUS_CLOCK] ?: false,
            showStatusNetworkSpeed = prefs[Keys.SHOW_STATUS_NETWORK_SPEED] ?: false,
            showWidgets = prefs[Keys.SHOW_WIDGETS] ?: true,
            widgetSkin = enumPref(prefs[Keys.WIDGET_SKIN], WidgetSkin.entries, WidgetSkin.MATCH_ICONS),
            widgetBackground = enumPref(prefs[Keys.WIDGET_BACKGROUND], WidgetBackground.entries, WidgetBackground.TRANSPARENT),
            tripleCalendarLayout = enumPref(prefs[Keys.TRIPLE_CALENDAR_LAYOUT], TripleCalendarLayout.entries, TripleCalendarLayout.ROWS),
            calendarSystem = enumPref(prefs[Keys.CALENDAR_SYSTEM], CalendarSystem.entries, CalendarSystem.GREGORIAN),
            tripleCalendarStrip = prefs[Keys.TRIPLE_CALENDAR_STRIP] ?: false,
            prayerTimesEnabled = prefs[Keys.PRAYER_TIMES_ENABLED] ?: false,
            prayerCityId = prefs[Keys.PRAYER_CITY_ID] ?: "dhaka",
            prayerMethod = enumPref(prefs[Keys.PRAYER_METHOD], PrayerMethod.entries, PrayerMethod.KARACHI),
            hanafiAsr = prefs[Keys.HANAFI_ASR] ?: false,
            useGpsForPrayer = prefs[Keys.USE_GPS_FOR_PRAYER] ?: false,
            wallpaperSource = enumPref(prefs[Keys.WALLPAPER_SOURCE], WallpaperSource.entries, WallpaperSource.BUNDLED_GIRIH),
            wallpaperUri = prefs[Keys.WALLPAPER_URI],
            autoWallpaperScrim = prefs[Keys.AUTO_WALLPAPER_SCRIM] ?: true,
            syncLockWallpaper = prefs[Keys.SYNC_LOCK_WALLPAPER] ?: false,
            frostedGlass = prefs[Keys.FROSTED_GLASS] ?: true,
            materialYouEnabled = prefs[Keys.MATERIAL_YOU_ENABLED] ?: false,
            drawerSort = enumPref(prefs[Keys.DRAWER_SORT], DrawerSort.entries, DrawerSort.ALPHABETICAL),
            showDrawerIndexRail = prefs[Keys.SHOW_DRAWER_INDEX_RAIL] ?: true,
            drawerAutoFocusSearch = prefs[Keys.DRAWER_AUTO_FOCUS_SEARCH] ?: false,
            drawerSearchPlacement = enumPref(prefs[Keys.DRAWER_SEARCH_PLACEMENT], SearchPlacement.entries, SearchPlacement.TOP),
            drawerSmartFeatures = prefs[Keys.DRAWER_SMART_FEATURES] ?: true,
            notificationBadgesEnabled = prefs[Keys.NOTIFICATION_BADGES_ENABLED] ?: false,
            badgeStyle = enumPref(prefs[Keys.BADGE_STYLE], BadgeStyle.entries, BadgeStyle.COUNT),
            showNotificationPreview = prefs[Keys.SHOW_NOTIFICATION_PREVIEW] ?: true,
            swipeDownAction = enumPref(prefs[Keys.SWIPE_DOWN_ACTION], SwipeDownAction.entries, SwipeDownAction.CONTROL_CENTER),
            doubleTapAction = enumPref(prefs[Keys.DOUBLE_TAP_ACTION], DoubleTapAction.entries, DoubleTapAction.NONE),
            iconSwipeAction = enumPref(prefs[Keys.ICON_SWIPE_ACTION], IconSwipeAction.entries, IconSwipeAction.POPUP),
            drawerCategoryGroups = prefs[Keys.DRAWER_CATEGORY_GROUPS] ?: false,
            oneHandedMode = prefs[Keys.ONE_HANDED_MODE] ?: false,
            controlCenterContrastMode = prefs[Keys.CC_CONTRAST_MODE] ?: false,
            clockTimeFormat = enumPref(prefs[Keys.CLOCK_TIME_FORMAT], ClockTimeFormat.entries, ClockTimeFormat.SYSTEM),
            motionScale = (prefs[Keys.MOTION_SCALE] ?: 1.0f)
                .let { if (it <= 0f) 0f else it.coerceIn(0.5f, 2.0f) },
            drawerEffect = enumPref(prefs[Keys.DRAWER_EFFECT], DrawerMotionEffect.entries, DrawerMotionEffect.SLIDE),
            pageEffect = enumPref(prefs[Keys.PAGE_EFFECT], PageMotionEffect.entries, PageMotionEffect.SPRING),
            folderEffect = enumPref(prefs[Keys.FOLDER_EFFECT], FolderMotionEffect.entries, FolderMotionEffect.SCALE),
            controlCenterEffect = enumPref(prefs[Keys.CC_EFFECT], DrawerMotionEffect.entries, DrawerMotionEffect.SLIDE),
            iconTapEffect = enumPref(prefs[Keys.ICON_TAP_EFFECT], TapMotionEffect.entries, TapMotionEffect.BOUNCE),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun save(settings: LauncherSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.GEOMETRY_ENABLED] = settings.geometryEnabled
            prefs[Keys.GIRIH_PATTERN] = settings.girihPattern.name
            prefs[Keys.GIRIH_WEIGHT] = settings.girihWeight.name
            prefs[Keys.GRID_COLUMNS] = settings.gridColumns.coerceIn(3, 6)
            prefs[Keys.GRID_ROWS] = settings.gridRows.coerceIn(4, 6)
            prefs[Keys.DRAWER_GRID_COLUMNS] = settings.drawerGridColumns.coerceIn(4, 7)
            prefs[Keys.DOCK_SIZE] = settings.dockSize.coerceIn(3, 5)
            prefs[Keys.SHOW_DOCK] = settings.showDock
            prefs[Keys.DOCK_SEARCH_BAR] = settings.dockSearchBar
            prefs[Keys.SHOW_ALL_APPS_BUTTON] = settings.showAllAppsButton
            prefs[Keys.SHOW_LABELS] = settings.showLabels
            prefs[Keys.ICON_SHAPE] = settings.iconShape.name
            prefs[Keys.ICON_SIZE] = settings.iconSize.name
            prefs[Keys.ICON_STYLE] = settings.iconStyle.name
            val pack = settings.iconPackPackage
            if (pack == null) prefs.remove(Keys.ICON_PACK_PACKAGE) else prefs[Keys.ICON_PACK_PACKAGE] = pack
            prefs[Keys.CLOCK_STYLE] = settings.clockStyle.name
            prefs[Keys.SHOW_HOME_CLOCK] = settings.showHomeClock
            prefs[Keys.CLOCK_ALIGNMENT] = settings.clockAlignment.name
            prefs[Keys.CLOCK_SCALE] = settings.clockScale.name
            prefs[Keys.SHOW_CLOCK_DATE] = settings.showClockDate
            prefs[Keys.SHOW_CLOCK_SECONDS] = settings.showClockSeconds
            prefs[Keys.ANALOG_CLOCK_STYLE] = settings.analogClockStyle.name
            prefs[Keys.FONT_CHOICE] = settings.fontChoice.name
            val fontPath = settings.customFontPath
            if (fontPath == null) prefs.remove(Keys.CUSTOM_FONT_PATH) else prefs[Keys.CUSTOM_FONT_PATH] = fontPath
            prefs[Keys.SHOW_STATUS_STRIP] = settings.showStatusStrip
            prefs[Keys.SHOW_STATUS_SIM] = settings.showStatusSim
            prefs[Keys.SHOW_STATUS_CLOCK] = settings.showStatusClock
            prefs[Keys.SHOW_STATUS_NETWORK_SPEED] = settings.showStatusNetworkSpeed
            prefs[Keys.SHOW_WIDGETS] = settings.showWidgets
            prefs[Keys.WIDGET_SKIN] = settings.widgetSkin.name
            prefs[Keys.WIDGET_BACKGROUND] = settings.widgetBackground.name
            prefs[Keys.TRIPLE_CALENDAR_LAYOUT] = settings.tripleCalendarLayout.name
            prefs[Keys.CALENDAR_SYSTEM] = settings.calendarSystem.name
            prefs[Keys.TRIPLE_CALENDAR_STRIP] = settings.tripleCalendarStrip
            prefs[Keys.PRAYER_TIMES_ENABLED] = settings.prayerTimesEnabled
            prefs[Keys.PRAYER_CITY_ID] = settings.prayerCityId
            prefs[Keys.PRAYER_METHOD] = settings.prayerMethod.name
            prefs[Keys.HANAFI_ASR] = settings.hanafiAsr
            prefs[Keys.USE_GPS_FOR_PRAYER] = settings.useGpsForPrayer
            prefs[Keys.WALLPAPER_SOURCE] = settings.wallpaperSource.name
            val uri = settings.wallpaperUri
            if (uri == null) prefs.remove(Keys.WALLPAPER_URI) else prefs[Keys.WALLPAPER_URI] = uri
            prefs[Keys.AUTO_WALLPAPER_SCRIM] = settings.autoWallpaperScrim
            prefs[Keys.SYNC_LOCK_WALLPAPER] = settings.syncLockWallpaper
            prefs[Keys.FROSTED_GLASS] = settings.frostedGlass
            prefs[Keys.MATERIAL_YOU_ENABLED] = settings.materialYouEnabled
            prefs[Keys.DRAWER_SORT] = settings.drawerSort.name
            prefs[Keys.SHOW_DRAWER_INDEX_RAIL] = settings.showDrawerIndexRail
            prefs[Keys.DRAWER_AUTO_FOCUS_SEARCH] = settings.drawerAutoFocusSearch
            prefs[Keys.DRAWER_SEARCH_PLACEMENT] = settings.drawerSearchPlacement.name
            prefs[Keys.DRAWER_SMART_FEATURES] = settings.drawerSmartFeatures
            prefs[Keys.NOTIFICATION_BADGES_ENABLED] = settings.notificationBadgesEnabled
            prefs[Keys.BADGE_STYLE] = settings.badgeStyle.name
            prefs[Keys.SHOW_NOTIFICATION_PREVIEW] = settings.showNotificationPreview
            prefs[Keys.SWIPE_DOWN_ACTION] = settings.swipeDownAction.name
            prefs[Keys.DOUBLE_TAP_ACTION] = settings.doubleTapAction.name
            prefs[Keys.ICON_SWIPE_ACTION] = settings.iconSwipeAction.name
            prefs[Keys.DRAWER_CATEGORY_GROUPS] = settings.drawerCategoryGroups
            prefs[Keys.ONE_HANDED_MODE] = settings.oneHandedMode
            prefs[Keys.CC_CONTRAST_MODE] = settings.controlCenterContrastMode
            prefs[Keys.CLOCK_TIME_FORMAT] = settings.clockTimeFormat.name
            prefs[Keys.MOTION_SCALE] = settings.motionScale.let { if (it <= 0f) 0f else it.coerceIn(0.5f, 2.0f) }
            prefs[Keys.DRAWER_EFFECT] = settings.drawerEffect.name
            prefs[Keys.PAGE_EFFECT] = settings.pageEffect.name
            prefs[Keys.FOLDER_EFFECT] = settings.folderEffect.name
            prefs[Keys.CC_EFFECT] = settings.controlCenterEffect.name
            prefs[Keys.ICON_TAP_EFFECT] = settings.iconTapEffect.name
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = settings.onboardingCompleted
        }
    }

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

    private fun <E : Enum<E>> enumPref(raw: String?, entries: List<E>, default: E): E =
        raw?.let { s -> entries.firstOrNull { it.name == s } } ?: default

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GEOMETRY_ENABLED = booleanPreferencesKey("geometry_enabled")
        val GIRIH_PATTERN = stringPreferencesKey("girih_pattern")
        val GIRIH_WEIGHT = stringPreferencesKey("girih_weight")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val DRAWER_GRID_COLUMNS = intPreferencesKey("drawer_grid_columns")
        val DOCK_SIZE = intPreferencesKey("dock_size")
        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val DOCK_SEARCH_BAR = booleanPreferencesKey("dock_search_bar")
        val SHOW_ALL_APPS_BUTTON = booleanPreferencesKey("show_all_apps_button")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val SHOW_HOME_CLOCK = booleanPreferencesKey("show_home_clock")
        val CLOCK_ALIGNMENT = stringPreferencesKey("clock_alignment")
        val CLOCK_SCALE = stringPreferencesKey("clock_scale")
        val SHOW_CLOCK_DATE = booleanPreferencesKey("show_clock_date")
        val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
        val ANALOG_CLOCK_STYLE = stringPreferencesKey("analog_clock_style")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val SHOW_STATUS_STRIP = booleanPreferencesKey("show_status_strip")
        val SHOW_STATUS_SIM = booleanPreferencesKey("show_status_sim")
        val SHOW_STATUS_CLOCK = booleanPreferencesKey("show_status_clock")
        val SHOW_STATUS_NETWORK_SPEED = booleanPreferencesKey("show_status_network_speed")
        val SHOW_WIDGETS = booleanPreferencesKey("show_widgets")
        val WIDGET_SKIN = stringPreferencesKey("widget_skin")
        val WIDGET_BACKGROUND = stringPreferencesKey("widget_background")
        val TRIPLE_CALENDAR_LAYOUT = stringPreferencesKey("triple_calendar_layout")
        val CALENDAR_SYSTEM = stringPreferencesKey("calendar_system")
        val TRIPLE_CALENDAR_STRIP = booleanPreferencesKey("triple_calendar_strip")
        val PRAYER_TIMES_ENABLED = booleanPreferencesKey("prayer_times_enabled")
        val PRAYER_CITY_ID = stringPreferencesKey("prayer_city_id")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val HANAFI_ASR = booleanPreferencesKey("hanafi_asr")
        val USE_GPS_FOR_PRAYER = booleanPreferencesKey("use_gps_for_prayer")
        val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val AUTO_WALLPAPER_SCRIM = booleanPreferencesKey("auto_wallpaper_scrim")
        val SYNC_LOCK_WALLPAPER = booleanPreferencesKey("sync_lock_wallpaper")
        val FROSTED_GLASS = booleanPreferencesKey("frosted_glass")
        val MATERIAL_YOU_ENABLED = booleanPreferencesKey("material_you_enabled")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val SHOW_DRAWER_INDEX_RAIL = booleanPreferencesKey("show_drawer_index_rail")
        val DRAWER_AUTO_FOCUS_SEARCH = booleanPreferencesKey("drawer_auto_focus_search")
        val DRAWER_SEARCH_PLACEMENT = stringPreferencesKey("drawer_search_placement")
        val DRAWER_SMART_FEATURES = booleanPreferencesKey("drawer_smart_features")
        val NOTIFICATION_BADGES_ENABLED = booleanPreferencesKey("notification_badges_enabled")
        val BADGE_STYLE = stringPreferencesKey("badge_style")
        val SHOW_NOTIFICATION_PREVIEW = booleanPreferencesKey("show_notification_preview")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val ICON_SWIPE_ACTION = stringPreferencesKey("icon_swipe_action")
        val DRAWER_CATEGORY_GROUPS = booleanPreferencesKey("drawer_category_groups")
        val ONE_HANDED_MODE = booleanPreferencesKey("one_handed_mode")
        val CC_CONTRAST_MODE = booleanPreferencesKey("cc_contrast_mode")
        val CLOCK_TIME_FORMAT = stringPreferencesKey("clock_time_format")
        val MOTION_SCALE = floatPreferencesKey("motion_scale")
        val DRAWER_EFFECT = stringPreferencesKey("drawer_effect")
        val PAGE_EFFECT = stringPreferencesKey("page_effect")
        val FOLDER_EFFECT = stringPreferencesKey("folder_effect")
        val CC_EFFECT = stringPreferencesKey("cc_effect")
        val ICON_TAP_EFFECT = stringPreferencesKey("icon_tap_effect")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
