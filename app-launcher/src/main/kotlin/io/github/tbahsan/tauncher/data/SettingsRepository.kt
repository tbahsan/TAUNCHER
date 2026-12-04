package io.github.tbahsan.tauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.WallpaperSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// One DataStore instance per process, backed by a preferences file.
private val Context.settingsDataStore by preferencesDataStore(name = "launcher_settings")

/** Persists user customization locally. No network, account or analytics. */
class SettingsRepository(private val context: Context) {

    val settings: Flow<LauncherSettings> = context.settingsDataStore.data.map { prefs ->
        LauncherSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                ?: ThemeMode.SYSTEM,
            geometryEnabled = prefs[Keys.GEOMETRY_ENABLED] ?: true,
            gridColumns = prefs[Keys.GRID_COLUMNS] ?: 4,
            drawerGridColumns = prefs[Keys.DRAWER_GRID_COLUMNS] ?: 5,
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            showStatusStrip = prefs[Keys.SHOW_STATUS_STRIP] ?: true,
            calendarSystem = prefs[Keys.CALENDAR_SYSTEM]
                ?.let { stored -> CalendarSystem.entries.firstOrNull { it.name == stored } }
                ?: CalendarSystem.GREGORIAN,
            prayerTimesEnabled = prefs[Keys.PRAYER_TIMES_ENABLED] ?: false,
            wallpaperSource = prefs[Keys.WALLPAPER_SOURCE]
                ?.let { stored -> WallpaperSource.entries.firstOrNull { it.name == stored } }
                ?: WallpaperSource.BUNDLED_GIRIH,
            wallpaperUri = prefs[Keys.WALLPAPER_URI],
            iconPackPackage = prefs[Keys.ICON_PACK_PACKAGE],
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setGeometryEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.GEOMETRY_ENABLED] = enabled }
    }

    suspend fun setGridColumns(columns: Int) {
        context.settingsDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(3, 6) }
    }

    suspend fun setDrawerGridColumns(columns: Int) {
        context.settingsDataStore.edit { it[Keys.DRAWER_GRID_COLUMNS] = columns.coerceIn(4, 7) }
    }

    suspend fun setShowLabels(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun setCalendarSystem(system: CalendarSystem) {
        context.settingsDataStore.edit { it[Keys.CALENDAR_SYSTEM] = system.name }
    }

    suspend fun setPrayerTimesEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PRAYER_TIMES_ENABLED] = enabled }
    }

    /**
     * Write the whole settings object in one transaction — this is what the
     * settings sheet calls. One edit block = one atomic update, no torn reads.
     */
    suspend fun save(settings: LauncherSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.GEOMETRY_ENABLED] = settings.geometryEnabled
            prefs[Keys.GRID_COLUMNS] = settings.gridColumns.coerceIn(3, 6)
            prefs[Keys.DRAWER_GRID_COLUMNS] = settings.drawerGridColumns.coerceIn(4, 7)
            prefs[Keys.SHOW_LABELS] = settings.showLabels
            prefs[Keys.SHOW_STATUS_STRIP] = settings.showStatusStrip
            prefs[Keys.CALENDAR_SYSTEM] = settings.calendarSystem.name
            prefs[Keys.PRAYER_TIMES_ENABLED] = settings.prayerTimesEnabled
            prefs[Keys.WALLPAPER_SOURCE] = settings.wallpaperSource.name
            // Local val: a cross-module public property can't be smart-cast.
            val uri = settings.wallpaperUri
            if (uri == null) {
                prefs.remove(Keys.WALLPAPER_URI)
            } else {
                prefs[Keys.WALLPAPER_URI] = uri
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
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val DRAWER_GRID_COLUMNS = intPreferencesKey("drawer_grid_columns")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val SHOW_STATUS_STRIP = booleanPreferencesKey("show_status_strip")
        val CALENDAR_SYSTEM = stringPreferencesKey("calendar_system")
        val PRAYER_TIMES_ENABLED = booleanPreferencesKey("prayer_times_enabled")
        val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
    }
}
