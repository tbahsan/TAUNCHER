package io.github.tbahsan.tauncher.data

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
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin

/**
 * Complete snapshot exported to / restored from one `taunch/1` JSON file
 * via Storage Access Framework (PROJECT.md §2 rows 16 & 19).
 *
 * Pure Kotlin — zero external JSON libraries, backwards-compatible with v0.1–v0.3 backups.
 */
data class TauncherBackup(
    val schema: String = SCHEMA_V1,
    val settings: LauncherSettings,
    val layout: HomeLayout,
) {
    companion object {
        const val SCHEMA_V1 = "taunch/1"
    }
}

object BackupCodec {

    fun encode(backup: TauncherBackup): String {
        val s = backup.settings
        val l = backup.layout
        return buildString {
            append("{\n")
            append("  \"schema\": ").append(jsonStr(backup.schema)).append(",\n")
            append("  \"settings\": {\n")
            append("    \"themeMode\": ").append(jsonStr(s.themeMode.name)).append(",\n")
            append("    \"geometryEnabled\": ").append(s.geometryEnabled).append(",\n")
            append("    \"girihPattern\": ").append(jsonStr(s.girihPattern.name)).append(",\n")
            append("    \"girihWeight\": ").append(jsonStr(s.girihWeight.name)).append(",\n")
            append("    \"gridColumns\": ").append(s.gridColumns).append(",\n")
            append("    \"gridRows\": ").append(s.gridRows).append(",\n")
            append("    \"drawerGridColumns\": ").append(s.drawerGridColumns).append(",\n")
            append("    \"dockSize\": ").append(s.dockSize).append(",\n")
            append("    \"showDock\": ").append(s.showDock).append(",\n")
            append("    \"dockSearchBar\": ").append(s.dockSearchBar).append(",\n")
            append("    \"showAllAppsButton\": ").append(s.showAllAppsButton).append(",\n")
            append("    \"showLabels\": ").append(s.showLabels).append(",\n")
            append("    \"iconShape\": ").append(jsonStr(s.iconShape.name)).append(",\n")
            append("    \"iconSize\": ").append(jsonStr(s.iconSize.name)).append(",\n")
            append("    \"iconStyle\": ").append(jsonStr(s.iconStyle.name)).append(",\n")
            append("    \"iconPackPackage\": ").append(jsonNullableStr(s.iconPackPackage)).append(",\n")
            append("    \"clockStyle\": ").append(jsonStr(s.clockStyle.name)).append(",\n")
            append("    \"showHomeClock\": ").append(s.showHomeClock).append(",\n")
            append("    \"clockAlignment\": ").append(jsonStr(s.clockAlignment.name)).append(",\n")
            append("    \"clockScale\": ").append(jsonStr(s.clockScale.name)).append(",\n")
            append("    \"showClockDate\": ").append(s.showClockDate).append(",\n")
            append("    \"showClockSeconds\": ").append(s.showClockSeconds).append(",\n")
            append("    \"analogClockStyle\": ").append(jsonStr(s.analogClockStyle.name)).append(",\n")
            append("    \"fontChoice\": ").append(jsonStr(s.fontChoice.name)).append(",\n")
            append("    \"showStatusStrip\": ").append(s.showStatusStrip).append(",\n")
            append("    \"showStatusSim\": ").append(s.showStatusSim).append(",\n")
            append("    \"showStatusClock\": ").append(s.showStatusClock).append(",\n")
            append("    \"showStatusNetworkSpeed\": ").append(s.showStatusNetworkSpeed).append(",\n")
            append("    \"showWidgets\": ").append(s.showWidgets).append(",\n")
            append("    \"widgetSkin\": ").append(jsonStr(s.widgetSkin.name)).append(",\n")
            append("    \"widgetBackground\": ").append(jsonStr(s.widgetBackground.name)).append(",\n")
            append("    \"tripleCalendarLayout\": ").append(jsonStr(s.tripleCalendarLayout.name)).append(",\n")
            append("    \"calendarSystem\": ").append(jsonStr(s.calendarSystem.name)).append(",\n")
            append("    \"tripleCalendarStrip\": ").append(s.tripleCalendarStrip).append(",\n")
            append("    \"prayerTimesEnabled\": ").append(s.prayerTimesEnabled).append(",\n")
            append("    \"prayerCityId\": ").append(jsonStr(s.prayerCityId)).append(",\n")
            append("    \"prayerMethod\": ").append(jsonStr(s.prayerMethod.name)).append(",\n")
            append("    \"hanafiAsr\": ").append(s.hanafiAsr).append(",\n")
            append("    \"useGpsForPrayer\": ").append(s.useGpsForPrayer).append(",\n")
            append("    \"wallpaperSource\": ").append(jsonStr(s.wallpaperSource.name)).append(",\n")
            append("    \"autoWallpaperScrim\": ").append(s.autoWallpaperScrim).append(",\n")
            append("    \"syncLockWallpaper\": ").append(s.syncLockWallpaper).append(",\n")
            append("    \"frostedGlass\": ").append(s.frostedGlass).append(",\n")
            append("    \"materialYouEnabled\": ").append(s.materialYouEnabled).append(",\n")
            append("    \"drawerSort\": ").append(jsonStr(s.drawerSort.name)).append(",\n")
            append("    \"showDrawerIndexRail\": ").append(s.showDrawerIndexRail).append(",\n")
            append("    \"drawerAutoFocusSearch\": ").append(s.drawerAutoFocusSearch).append(",\n")
            append("    \"drawerSearchPlacement\": ").append(jsonStr(s.drawerSearchPlacement.name)).append(",\n")
            append("    \"drawerSmartFeatures\": ").append(s.drawerSmartFeatures).append(",\n")
            append("    \"notificationBadgesEnabled\": ").append(s.notificationBadgesEnabled).append(",\n")
            append("    \"badgeStyle\": ").append(jsonStr(s.badgeStyle.name)).append(",\n")
            append("    \"showNotificationPreview\": ").append(s.showNotificationPreview).append(",\n")
            append("    \"swipeDownAction\": ").append(jsonStr(s.swipeDownAction.name)).append(",\n")
            append("    \"doubleTapAction\": ").append(jsonStr(s.doubleTapAction.name)).append(",\n")
            append("    \"iconSwipeAction\": ").append(jsonStr(s.iconSwipeAction.name)).append(",\n")
            append("    \"drawerCategoryGroups\": ").append(s.drawerCategoryGroups).append(",\n")
            append("    \"oneHandedMode\": ").append(s.oneHandedMode).append(",\n")
            append("    \"controlCenterContrastMode\": ").append(s.controlCenterContrastMode).append(",\n")
            append("    \"clockTimeFormat\": ").append(jsonStr(s.clockTimeFormat.name)).append(",\n")
            append("    \"motionScale\": ").append(s.motionScale).append(",\n")
            append("    \"drawerEffect\": ").append(jsonStr(s.drawerEffect.name)).append(",\n")
            append("    \"pageEffect\": ").append(jsonStr(s.pageEffect.name)).append(",\n")
            append("    \"folderEffect\": ").append(jsonStr(s.folderEffect.name)).append(",\n")
            append("    \"controlCenterEffect\": ").append(jsonStr(s.controlCenterEffect.name)).append(",\n")
            append("    \"iconTapEffect\": ").append(jsonStr(s.iconTapEffect.name)).append(",\n")
            append("    \"hapticsEnabled\": ").append(s.hapticsEnabled).append(",\n")
            append("    \"onboardingCompleted\": ").append(s.onboardingCompleted).append("\n")
            append("  },\n")
            append("  \"layout\": {\n")
            append("    \"custom\": ").append(l.custom).append(",\n")
            append("    \"order\": ").append(jsonStringArray(l.order)).append(",\n")
            append("    \"dock\": ").append(jsonStringArray(l.dock)).append(",\n")
            append("    \"hidden\": ").append(jsonStringArray(l.hidden.sorted())).append(",\n")
            append("    \"hiddenPinHash\": ").append(jsonNullableStr(l.hiddenPinHash)).append(",\n")
            append("    \"folders\": ").append(jsonFoldersArray(l.folders)).append(",\n")
            append("    \"widgetStack\": ").append(jsonStringArray(l.widgetStack)).append(",\n")
            append("    \"widgetBgOverrides\": ").append(jsonOverrideMap(l.widgetBgOverrides)).append(",\n")
            append("    \"widgetSkinOverrides\": ").append(jsonSkinMap(l.widgetSkinOverrides)).append(",\n")
            append("    \"placements\": ").append(jsonPlacementsArray(l.placements)).append(",\n")
            append("    \"pageCount\": ").append(l.pageCount).append(",\n")
            append("    \"customLabels\": ").append(jsonStrMap(l.customLabels)).append(",\n")
            append("    \"customIcons\": ").append(jsonStrMap(l.customIcons)).append(",\n")
            append("    \"quickNote\": ").append(jsonStr(l.quickNote)).append(",\n")
            append("    \"webShortcuts\": ").append(jsonWebShortcutsArray(l.webShortcuts)).append(",\n")
            append("    \"recentSearches\": ").append(jsonStringArray(l.recentSearches)).append(",\n")
            append("    \"categoryOverrides\": ").append(jsonCategoryMap(l.categoryOverrides)).append("\n")
            append("  }\n")
            append("}\n")
        }
    }

    /** Decode a `taunch/1` JSON string. Returns Failure on invalid or unsupported files. */
    fun decode(raw: String): Result<TauncherBackup> = runCatching {
        val root = MiniJson(raw).parseObject()
        val schema = root["schema"] as? String
            ?: throw IllegalArgumentException("Missing schema field")
        if (schema != TauncherBackup.SCHEMA_V1) {
            throw IllegalArgumentException("Unsupported backup schema: $schema")
        }

        @Suppress("UNCHECKED_CAST")
        val sMap = root["settings"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val lMap = root["layout"] as? Map<String, Any?> ?: emptyMap()

        val defaults = LauncherSettings()
        val parsedFont = enumOrDefault(sMap["fontChoice"], FontChoice.entries, defaults.fontChoice)
        val settings = LauncherSettings(
            themeMode = enumOrDefault(sMap["themeMode"], ThemeMode.entries, defaults.themeMode),
            geometryEnabled = (sMap["geometryEnabled"] as? Boolean) ?: defaults.geometryEnabled,
            girihPattern = enumOrDefault(sMap["girihPattern"], GirihPattern.entries, defaults.girihPattern),
            girihWeight = enumOrDefault(sMap["girihWeight"], GirihWeight.entries, defaults.girihWeight),
            gridColumns = ((sMap["gridColumns"] as? Number)?.toInt() ?: defaults.gridColumns).coerceIn(3, 6),
            gridRows = ((sMap["gridRows"] as? Number)?.toInt() ?: defaults.gridRows).coerceIn(4, 6),
            drawerGridColumns = ((sMap["drawerGridColumns"] as? Number)?.toInt() ?: defaults.drawerGridColumns).coerceIn(4, 7),
            dockSize = ((sMap["dockSize"] as? Number)?.toInt() ?: defaults.dockSize).coerceIn(3, 5),
            showDock = (sMap["showDock"] as? Boolean) ?: defaults.showDock,
            dockSearchBar = (sMap["dockSearchBar"] as? Boolean) ?: defaults.dockSearchBar,
            showAllAppsButton = (sMap["showAllAppsButton"] as? Boolean) ?: defaults.showAllAppsButton,
            showLabels = (sMap["showLabels"] as? Boolean) ?: defaults.showLabels,
            iconShape = enumOrDefault(sMap["iconShape"], IconShape.entries, defaults.iconShape),
            iconSize = enumOrDefault(sMap["iconSize"], IconSize.entries, defaults.iconSize),
            iconStyle = enumOrDefault(sMap["iconStyle"], BuiltInIconStyle.entries, defaults.iconStyle),
            iconPackPackage = sMap["iconPackPackage"] as? String,
            clockStyle = enumOrDefault(sMap["clockStyle"], ClockStyle.entries, defaults.clockStyle),
            showHomeClock = (sMap["showHomeClock"] as? Boolean) ?: defaults.showHomeClock,
            clockAlignment = enumOrDefault(sMap["clockAlignment"], ClockAlignment.entries, defaults.clockAlignment),
            clockScale = enumOrDefault(sMap["clockScale"], ClockSize.entries, defaults.clockScale),
            showClockDate = (sMap["showClockDate"] as? Boolean) ?: defaults.showClockDate,
            showClockSeconds = (sMap["showClockSeconds"] as? Boolean) ?: defaults.showClockSeconds,
            analogClockStyle = enumOrDefault(sMap["analogClockStyle"], AnalogClockStyle.entries, defaults.analogClockStyle),
            fontChoice = if (parsedFont == FontChoice.CUSTOM) FontChoice.SANS else parsedFont,
            customFontPath = null,
            showStatusStrip = (sMap["showStatusStrip"] as? Boolean) ?: defaults.showStatusStrip,
            showStatusSim = (sMap["showStatusSim"] as? Boolean) ?: defaults.showStatusSim,
            showStatusClock = (sMap["showStatusClock"] as? Boolean) ?: defaults.showStatusClock,
            showStatusNetworkSpeed = (sMap["showStatusNetworkSpeed"] as? Boolean) ?: defaults.showStatusNetworkSpeed,
            showWidgets = (sMap["showWidgets"] as? Boolean) ?: defaults.showWidgets,
            widgetSkin = enumOrDefault(sMap["widgetSkin"], WidgetSkin.entries, defaults.widgetSkin),
            widgetBackground = enumOrDefault(sMap["widgetBackground"], WidgetBackground.entries, defaults.widgetBackground),
            tripleCalendarLayout = enumOrDefault(sMap["tripleCalendarLayout"], TripleCalendarLayout.entries, defaults.tripleCalendarLayout),
            calendarSystem = enumOrDefault(sMap["calendarSystem"], CalendarSystem.entries, defaults.calendarSystem),
            tripleCalendarStrip = (sMap["tripleCalendarStrip"] as? Boolean) ?: defaults.tripleCalendarStrip,
            prayerTimesEnabled = (sMap["prayerTimesEnabled"] as? Boolean) ?: defaults.prayerTimesEnabled,
            prayerCityId = (sMap["prayerCityId"] as? String)?.ifBlank { null } ?: defaults.prayerCityId,
            prayerMethod = enumOrDefault(sMap["prayerMethod"], PrayerMethod.entries, defaults.prayerMethod),
            hanafiAsr = (sMap["hanafiAsr"] as? Boolean) ?: defaults.hanafiAsr,
            useGpsForPrayer = (sMap["useGpsForPrayer"] as? Boolean) ?: defaults.useGpsForPrayer,
            wallpaperSource = WallpaperSource.BUNDLED_GIRIH,
            wallpaperUri = null,
            autoWallpaperScrim = (sMap["autoWallpaperScrim"] as? Boolean) ?: defaults.autoWallpaperScrim,
            syncLockWallpaper = (sMap["syncLockWallpaper"] as? Boolean) ?: defaults.syncLockWallpaper,
            frostedGlass = (sMap["frostedGlass"] as? Boolean) ?: defaults.frostedGlass,
            materialYouEnabled = (sMap["materialYouEnabled"] as? Boolean) ?: defaults.materialYouEnabled,
            drawerSort = enumOrDefault(sMap["drawerSort"], DrawerSort.entries, defaults.drawerSort),
            showDrawerIndexRail = (sMap["showDrawerIndexRail"] as? Boolean) ?: defaults.showDrawerIndexRail,
            drawerAutoFocusSearch = (sMap["drawerAutoFocusSearch"] as? Boolean) ?: defaults.drawerAutoFocusSearch,
            drawerSearchPlacement = enumOrDefault(sMap["drawerSearchPlacement"], SearchPlacement.entries, defaults.drawerSearchPlacement),
            drawerSmartFeatures = (sMap["drawerSmartFeatures"] as? Boolean) ?: defaults.drawerSmartFeatures,
            notificationBadgesEnabled = (sMap["notificationBadgesEnabled"] as? Boolean) ?: defaults.notificationBadgesEnabled,
            badgeStyle = enumOrDefault(sMap["badgeStyle"], BadgeStyle.entries, defaults.badgeStyle),
            showNotificationPreview = (sMap["showNotificationPreview"] as? Boolean) ?: defaults.showNotificationPreview,
            swipeDownAction = enumOrDefault(sMap["swipeDownAction"], SwipeDownAction.entries, defaults.swipeDownAction),
            doubleTapAction = enumOrDefault(sMap["doubleTapAction"], DoubleTapAction.entries, defaults.doubleTapAction),
            iconSwipeAction = enumOrDefault(sMap["iconSwipeAction"], IconSwipeAction.entries, defaults.iconSwipeAction),
            drawerCategoryGroups = (sMap["drawerCategoryGroups"] as? Boolean) ?: defaults.drawerCategoryGroups,
            oneHandedMode = (sMap["oneHandedMode"] as? Boolean) ?: defaults.oneHandedMode,
            controlCenterContrastMode = (sMap["controlCenterContrastMode"] as? Boolean) ?: defaults.controlCenterContrastMode,
            clockTimeFormat = enumOrDefault(sMap["clockTimeFormat"], ClockTimeFormat.entries, defaults.clockTimeFormat),
            motionScale = ((sMap["motionScale"] as? Number)?.toFloat() ?: defaults.motionScale)
                .let { if (it <= 0f) 0f else it.coerceIn(0.5f, 2.0f) },
            drawerEffect = enumOrDefault(sMap["drawerEffect"], DrawerMotionEffect.entries, defaults.drawerEffect),
            pageEffect = enumOrDefault(sMap["pageEffect"], PageMotionEffect.entries, defaults.pageEffect),
            folderEffect = enumOrDefault(sMap["folderEffect"], FolderMotionEffect.entries, defaults.folderEffect),
            controlCenterEffect = enumOrDefault(sMap["controlCenterEffect"], DrawerMotionEffect.entries, defaults.controlCenterEffect),
            iconTapEffect = enumOrDefault(sMap["iconTapEffect"], TapMotionEffect.entries, defaults.iconTapEffect),
            hapticsEnabled = (sMap["hapticsEnabled"] as? Boolean) ?: defaults.hapticsEnabled,
            onboardingCompleted = (sMap["onboardingCompleted"] as? Boolean) ?: true,
        )

        @Suppress("UNCHECKED_CAST")
        val rawFolders = lMap["folders"] as? List<*> ?: emptyList<Any?>()
        val folders = rawFolders.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val fm = item as? Map<String, Any?> ?: return@mapNotNull null
            val id = (fm["id"] as? String)?.ifBlank { null } ?: return@mapNotNull null
            val name = (fm["name"] as? String)?.ifBlank { null } ?: return@mapNotNull null
            val pkgs = stringList(fm["packages"])
            if (pkgs.isEmpty()) null else HomeFolder(id, name, pkgs)
        }

        @Suppress("UNCHECKED_CAST")
        val rawOverrides = lMap["widgetBgOverrides"] as? Map<String, Any?>
        val overrides = LinkedHashMap<String, WidgetBgOverride>()
        if (rawOverrides != null) {
            for ((k, v) in rawOverrides) {
                val parsed = enumOrDefault(v, WidgetBgOverride.entries, WidgetBgOverride.INHERIT)
                if (parsed != WidgetBgOverride.INHERIT) overrides[k] = parsed
            }
        }

        @Suppress("UNCHECKED_CAST")
        val rawSkins = lMap["widgetSkinOverrides"] as? Map<String, Any?>
        val skinOverrides = LinkedHashMap<String, WidgetSkin>()
        if (rawSkins != null) {
            for ((k, v) in rawSkins) {
                val name = v as? String ?: continue
                WidgetSkin.entries.firstOrNull { it.name == name }?.let { skinOverrides[k] = it }
            }
        }

        @Suppress("UNCHECKED_CAST")
        val rawPlacements = lMap["placements"] as? List<*> ?: emptyList<Any?>()
        val placements = rawPlacements.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val pm = item as? Map<String, Any?> ?: return@mapNotNull null
            val id = (pm["id"] as? String)?.ifBlank { null } ?: return@mapNotNull null
            val kindName = pm["kind"] as? String ?: return@mapNotNull null
            val kind = PlacementKind.entries.firstOrNull { it.name == kindName } ?: return@mapNotNull null
            val key = (pm["key"] as? String)?.ifBlank { null } ?: return@mapNotNull null
            val page = (pm["page"] as? Number)?.toInt() ?: 0
            val col = (pm["col"] as? Number)?.toInt() ?: 0
            val row = (pm["row"] as? Number)?.toInt() ?: 0
            val spanCols = ((pm["spanCols"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
            val spanRows = ((pm["spanRows"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
            GridPlacement(id, kind, key, page, col, row, spanCols, spanRows)
        }

        val stack = stringList(lMap["widgetStack"]).ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }

        val webShortcuts = if (lMap.containsKey("webShortcuts")) {
            @Suppress("UNCHECKED_CAST")
            val rawShortcuts = lMap["webShortcuts"] as? List<*> ?: emptyList<Any?>()
            rawShortcuts.mapNotNull { item ->
                @Suppress("UNCHECKED_CAST")
                val sm = item as? Map<String, Any?> ?: return@mapNotNull null
                val id = (sm["id"] as? String)?.ifBlank { null } ?: return@mapNotNull null
                val name = (sm["name"] as? String)?.ifBlank { null } ?: return@mapNotNull null
                val url = (sm["url"] as? String)?.ifBlank { null } ?: return@mapNotNull null
                val createdAt = (sm["createdAt"] as? Number)?.toLong() ?: 0L
                WebShortcut(id, name, url, createdAt)
            }
        } else {
            WebShortcut.DEFAULTS
        }

        val recentSearches = stringList(lMap["recentSearches"]).take(HomeOrderLogic.MAX_RECENT_SEARCHES)

        @Suppress("UNCHECKED_CAST")
        val rawCatOverrides = lMap["categoryOverrides"] as? Map<String, Any?>
        val categoryOverrides = LinkedHashMap<String, AppCategory>()
        if (rawCatOverrides != null) {
            for ((k, v) in rawCatOverrides) {
                val catName = v as? String ?: continue
                AppCategory.entries.firstOrNull { it.name == catName && it != AppCategory.ALL }
                    ?.let { categoryOverrides[k] = it }
            }
        }

        val layout = HomeLayout(
            custom = (lMap["custom"] as? Boolean) ?: false,
            order = stringList(lMap["order"]),
            dock = stringList(lMap["dock"]),
            hidden = stringList(lMap["hidden"]).toSet(),
            hiddenPinHash = lMap["hiddenPinHash"] as? String,
            folders = folders,
            widgetStack = stack,
            widgetBgOverrides = overrides,
            widgetSkinOverrides = skinOverrides,
            hostWidgetIds = emptyList(),
            placements = placements,
            pageCount = ((lMap["pageCount"] as? Number)?.toInt() ?: 2).coerceIn(1, 8),
            customLabels = decodeStrMap(lMap["customLabels"]),
            customIcons = decodeStrMap(lMap["customIcons"]),
            quickNote = (lMap["quickNote"] as? String) ?: "",
            webShortcuts = webShortcuts,
            recentSearches = recentSearches,
            categoryOverrides = categoryOverrides,
        )

        TauncherBackup(schema = schema, settings = settings, layout = layout)
    }

    private fun decodeStrMap(raw: Any?): Map<String, String> {
        @Suppress("UNCHECKED_CAST")
        val m = raw as? Map<String, Any?> ?: return emptyMap()
        val out = LinkedHashMap<String, String>()
        for ((k, v) in m) {
            val s = v as? String
            if (k.isNotEmpty() && !s.isNullOrEmpty()) out[k] = s
        }
        return out
    }

    private fun <E : Enum<E>> enumOrDefault(raw: Any?, entries: List<E>, fallback: E): E {
        val name = raw as? String ?: return fallback
        return entries.firstOrNull { it.name == name } ?: fallback
    }

    private fun stringList(raw: Any?): List<String> =
        (raw as? List<*>)?.mapNotNull { it as? String }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun jsonNullableStr(value: String?): String = if (value == null) "null" else jsonStr(value)

    private fun jsonStringArray(items: List<String>): String =
        items.joinToString(prefix = "[", postfix = "]") { jsonStr(it) }

    private fun jsonOverrideMap(map: Map<String, WidgetBgOverride>): String {
        if (map.isEmpty()) return "{}"
        return map.entries.sortedBy { it.key }
            .joinToString(prefix = "{", postfix = "}") { "${jsonStr(it.key)}:${jsonStr(it.value.name)}" }
    }

    private fun jsonSkinMap(map: Map<String, WidgetSkin>): String {
        if (map.isEmpty()) return "{}"
        return map.entries.sortedBy { it.key }
            .joinToString(prefix = "{", postfix = "}") { "${jsonStr(it.key)}:${jsonStr(it.value.name)}" }
    }

    private fun jsonStrMap(map: Map<String, String>): String {
        if (map.isEmpty()) return "{}"
        return map.entries.sortedBy { it.key }
            .joinToString(prefix = "{", postfix = "}") { "${jsonStr(it.key)}:${jsonStr(it.value)}" }
    }

    private fun jsonFoldersArray(folders: List<HomeFolder>): String {
        if (folders.isEmpty()) return "[]"
        return folders.joinToString(prefix = "[", postfix = "]") { f ->
            "{\"id\":${jsonStr(f.id)},\"name\":${jsonStr(f.name)},\"packages\":${jsonStringArray(f.packages)}}"
        }
    }

    private fun jsonPlacementsArray(items: List<GridPlacement>): String {
        if (items.isEmpty()) return "[]"
        return items.joinToString(prefix = "[", postfix = "]") { p ->
            "{\"id\":${jsonStr(p.id)},\"kind\":${jsonStr(p.kind.name)},\"key\":${jsonStr(p.key)},\"page\":${p.page},\"col\":${p.col},\"row\":${p.row},\"spanCols\":${p.spanCols},\"spanRows\":${p.spanRows}}"
        }
    }

    private fun jsonWebShortcutsArray(items: List<WebShortcut>): String {
        if (items.isEmpty()) return "[]"
        return items.joinToString(prefix = "[", postfix = "]") { s ->
            "{\"id\":${jsonStr(s.id)},\"name\":${jsonStr(s.name)},\"url\":${jsonStr(s.url)},\"createdAt\":${s.createdAt}}"
        }
    }

    private fun jsonCategoryMap(map: Map<String, AppCategory>): String {
        val filtered = map.filterValues { it != AppCategory.ALL }
        if (filtered.isEmpty()) return "{}"
        return filtered.entries.sortedBy { it.key }
            .joinToString(prefix = "{", postfix = "}") { "${jsonStr(it.key)}:${jsonStr(it.value.name)}" }
    }

    private fun jsonStr(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    /** Minimal RFC 8259 JSON parser (zero dependencies, pure JVM). */
    private class MiniJson(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWs()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                skipWs()
                map[key] = parseValue()
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                skipWs()
                list.add(parseValue())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWs()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected '$ch' at $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Short unicode escape")
                                sb.append(src.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Bad escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isDouble = false
            if (pos < src.length && src[pos] == '.') {
                isDouble = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isDouble = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isDouble) token.toDouble() else token.toLong()
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at $pos")
            }
            pos++
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("Expected $lit at $pos")
            pos += lit.length
        }

        private fun skipWs() {
            while (pos < src.length && src[pos] in " \t\r\n") pos++
        }

        private fun peek(): Char {
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return src[pos]
        }
    }
}
