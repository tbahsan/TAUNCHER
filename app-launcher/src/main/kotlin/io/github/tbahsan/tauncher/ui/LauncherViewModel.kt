package io.github.tbahsan.tauncher.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppCategory
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppRepository
import io.github.tbahsan.tauncher.data.BackupCodec
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.GridPlacement
import io.github.tbahsan.tauncher.data.WebShortcut
import io.github.tbahsan.tauncher.data.WebShortcuts
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.HomeLayoutRepository
import io.github.tbahsan.tauncher.data.HomeOrderLogic
import io.github.tbahsan.tauncher.data.IconPackRepository
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.PackDrawableOption
import io.github.tbahsan.tauncher.data.PlacementKind
import io.github.tbahsan.tauncher.data.SettingsRepository
import io.github.tbahsan.tauncher.data.SimSlotStatus
import io.github.tbahsan.tauncher.data.SystemStatusRepository
import io.github.tbahsan.tauncher.data.TauncherBackup
import io.github.tbahsan.tauncher.service.NotificationBadgeStore
import io.github.tbahsan.tauncher.service.NotificationPreview
import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.IconSwipeAction
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Central state holder for Tauncher v0.4.0:
 * sparse grid placements, dock items/folders, universal built-in + external icon
 * rendering, custom labels/icons, local launch telemetry (Most Used sort),
 * live notification counts + previews, and atomic DataStore persistence.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val iconPackRepository = IconPackRepository(application)
    private val homeLayoutRepository = HomeLayoutRepository(application)
    private val statusRepository = SystemStatusRepository(application)

    private val _rawApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val _iconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    private val _systemDarkTheme = MutableStateFlow(
        (application.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES,
    )

    val iconPacks: StateFlow<List<InstalledIconPack>> = _iconPacks.asStateFlow()

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val layout: StateFlow<HomeLayout> = homeLayoutRepository.layout
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeLayout.AUTO)

    /** Web shortcuts exposed from HomeLayout for UI customization. */
    val webShortcuts: StateFlow<List<WebShortcut>> = layout.map { it.webShortcuts }
        .stateIn(viewModelScope, SharingStarted.Eagerly, WebShortcut.DEFAULTS)

    /** Recent searches exposed from HomeLayout for UI customization. */
    val recentSearches: StateFlow<List<String>> = layout.map { it.recentSearches }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val apps: StateFlow<List<AppInfo>> = combine(
        _rawApps,
        settings,
        layout,
        _systemDarkTheme,
    ) { raw, s, lay, sysDark ->
        val dark = when (s.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> sysDark
        }
        iconPackRepository.applyAll(
            apps = raw,
            packPackage = s.iconPackPackage,
            iconStyle = s.iconStyle,
            darkTheme = dark,
            customLabels = lay.customLabels,
            customIcons = lay.customIcons,
        ).map { app ->
            val overrideCat = lay.categoryOverrides[app.packageName]
            if (overrideCat != null && overrideCat != AppCategory.ALL) app.copy(category = overrideCat)
            else app
        }
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Resolved sparse grid placements. When the user hasn't customized yet (`!layout.custom`
     * and `placements.isEmpty()`), synthesizes a clean curated Page 0 instead of dumping
     * every installed app onto Home.
     */
    val effectivePlacements: StateFlow<List<GridPlacement>> = combine(
        apps,
        layout,
        settings,
    ) { all, lay, s ->
        when {
            lay.placements.isNotEmpty() -> lay.placements
            lay.custom && lay.order.isNotEmpty() -> {
                // Migrate legacy linear order cleanly onto sparse grid pages.
                val visible = HomeOrderLogic.resolve(all, lay) { it.packageName }
                val cols = s.gridColumns
                val rows = s.gridRows
                val perPage = cols * rows
                visible.mapIndexed { index, app ->
                    val page = index / perPage
                    val rem = index % perPage
                    GridPlacement(
                        id = "app_${app.packageName}",
                        kind = PlacementKind.APP,
                        key = app.packageName,
                        page = page,
                        col = rem % cols,
                        row = rem / cols,
                    )
                }
            }
            else -> {
                val visiblePkgs = all.filter { it.packageName !in lay.hidden }.map { it.packageName }
                HomeOrderLogic.seedCuratedHome(visiblePkgs, s.gridColumns, s.gridRows)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Legacy flat home app list (for quick lookup of packages currently placed on Home). */
    val homeApps: StateFlow<List<AppInfo>> = combine(apps, effectivePlacements, layout) { all, placed, lay ->
        val homePkgs = placed.filter { it.kind == PlacementKind.APP }.map { it.key }.toSet()
        val folderPkgs = lay.folders.flatMap { it.packages }.toSet()
        all.filter { it.packageName in homePkgs || it.packageName in folderPkgs }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Dock slots can hold app packages or `folder:<id>` references. */
    val dockSlotKeys: StateFlow<List<String>> = combine(apps, layout, settings) { all, lay, s ->
        val limit = s.dockSize.coerceIn(3, 5)
        if (lay.dock.isEmpty()) {
            all.filter { it.packageName !in lay.hidden }.take(limit).map { it.packageName }
        } else {
            val validApps = all.filter { it.packageName !in lay.hidden }.map { it.packageName }.toSet()
            val validFolders = lay.folders.map { it.id }.toSet()
            lay.dock.filter { key ->
                if (io.github.tbahsan.tauncher.data.DockSlotCodec.isFolder(key)) {
                    io.github.tbahsan.tauncher.data.DockSlotCodec.folderId(key) in validFolders
                } else {
                    key in validApps
                }
            }.take(limit)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dockApps: StateFlow<List<AppInfo>> = combine(apps, dockSlotKeys) { all, keys ->
        val byPkg = all.associateBy { it.packageName }
        keys.mapNotNull { byPkg[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val visibleDrawerApps: StateFlow<List<AppInfo>> = combine(apps, layout, settings) { all, lay, s ->
        val visible = all.filter { it.packageName !in lay.hidden }
        HomeOrderLogic.sortDrawer(
            apps = visible,
            sort = s.drawerSort,
            labelOf = { it.label },
            installTimeOf = { it.firstInstallTime },
            keyOf = { it.packageName },
            launchCounts = lay.launchCounts,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentOrSuggestedApps: StateFlow<List<AppInfo>> = combine(apps, layout) { all, lay ->
        val visible = all.filter { it.packageName !in lay.hidden }
        if (lay.launchCounts.isEmpty()) {
            visible.sortedByDescending { it.firstInstallTime }.take(5)
        } else {
            visible.sortedWith(
                compareByDescending<AppInfo> { lay.launchCounts[it.packageName] ?: 0 }
                    .thenByDescending { it.firstInstallTime },
            ).take(5)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenDrawerApps: StateFlow<List<AppInfo>> = combine(apps, layout) { all, lay ->
        all.filter { it.packageName in lay.hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeCustom: StateFlow<Boolean> = layout
        .map { it.custom || it.dock.isNotEmpty() || it.placements.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val battery: StateFlow<BatteryState> = statusRepository.battery
    val network: StateFlow<NetworkKind> = statusRepository.network
    val simSlots: StateFlow<List<SimSlotStatus>> = statusRepository.simSlots
    val hasPhonePermission: StateFlow<Boolean> = statusRepository.hasPhonePermission
    val notificationCounts: StateFlow<Map<String, Int>> = NotificationBadgeStore.counts
    val notificationPreviews: StateFlow<Map<String, NotificationPreview>> = NotificationBadgeStore.previews

    fun refreshSimStatus() {
        statusRepository.refreshSimStatus()
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reloadAppsAndPacks()
        }
    }

    init {
        reloadAppsAndPacks()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(application, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
        statusRepository.close()
        super.onCleared()
    }

    fun setSystemDarkTheme(dark: Boolean) {
        if (_systemDarkTheme.value != dark) _systemDarkTheme.value = dark
    }

    fun reloadAppsAndPacks() {
        viewModelScope.launch(Dispatchers.IO) {
            iconPackRepository.clearCache()
            _rawApps.value = repository.loadLaunchableApps()
            _iconPacks.value = iconPackRepository.installedPacks()
        }
    }

    fun loadPackDrawables(packPackage: String): List<PackDrawableOption> =
        iconPackRepository.listPackDrawables(packPackage)

    fun saveSettings(updated: LauncherSettings) {
        val prev = settings.value
        viewModelScope.launch {
            settingsRepository.save(updated)
            if (prev.showHomeClock != updated.showHomeClock) {
                val base = effectivePlacements.value
                val hasClock = base.any { it.kind == PlacementKind.BUILT_IN_WIDGET && it.key == BuiltInWidgetKind.HERO_CLOCK.name }
                if (updated.showHomeClock && !hasClock) {
                    if (!layout.value.custom && layout.value.placements.isEmpty()) {
                        homeLayoutRepository.setPlacements(base)
                    }
                    homeLayoutRepository.addPlacement(
                        kind = PlacementKind.BUILT_IN_WIDGET,
                        key = BuiltInWidgetKind.HERO_CLOCK.name,
                        spanCols = updated.gridColumns.coerceAtLeast(2),
                        spanRows = 1,
                        gridCols = updated.gridColumns,
                        gridRows = updated.gridRows,
                        preferredPage = 0,
                    )
                } else if (!updated.showHomeClock && hasClock) {
                    val filtered = base.filterNot { it.kind == PlacementKind.BUILT_IN_WIDGET && it.key == BuiltInWidgetKind.HERO_CLOCK.name }
                    homeLayoutRepository.setPlacements(filtered)
                }
            }
        }
    }

    fun setWallpaperUri(uri: String?) {
        viewModelScope.launch { settingsRepository.setWallpaperUri(uri) }
    }

    fun setCustomFontPath(path: String?) {
        viewModelScope.launch { settingsRepository.setCustomFontPath(path) }
    }

    // --- Sparse Grid & Widget Actions ---

    fun setPlacements(placements: List<GridPlacement>, pageCount: Int? = null) {
        viewModelScope.launch { homeLayoutRepository.setPlacements(placements, pageCount) }
    }

    fun setPageCount(count: Int) {
        viewModelScope.launch { homeLayoutRepository.setPageCount(count) }
    }

    fun addBuiltInWidget(kindName: String, spanCols: Int, spanRows: Int, preferredPage: Int = 0) {
        val s = settings.value
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.addPlacement(
                kind = PlacementKind.BUILT_IN_WIDGET,
                key = kindName,
                spanCols = spanCols,
                spanRows = spanRows,
                gridCols = s.gridColumns,
                gridRows = s.gridRows,
                preferredPage = preferredPage,
            )
            if (kindName == BuiltInWidgetKind.HERO_CLOCK.name && !s.showHomeClock) {
                settingsRepository.save(s.copy(showHomeClock = true))
            }
        }
    }

    fun movePlacement(id: String, targetPage: Int, targetCol: Int, targetRow: Int) {
        val s = settings.value
        val base = effectivePlacements.value
        val next = HomeOrderLogic.movePlacement(base, id, targetPage, targetCol, targetRow, s.gridColumns, s.gridRows)
        viewModelScope.launch { homeLayoutRepository.setPlacements(next) }
    }

    fun resizePlacement(id: String, col: Int, row: Int, spanCols: Int, spanRows: Int) {
        val s = settings.value
        val base = effectivePlacements.value
        val next = HomeOrderLogic.resizePlacementFromEdge(base, id, col, row, spanCols, spanRows, s.gridColumns, s.gridRows)
        viewModelScope.launch { homeLayoutRepository.setPlacements(next) }
    }

    fun removePlacement(id: String) {
        viewModelScope.launch {
            val base = effectivePlacements.value
            val target = base.firstOrNull { it.id == id }
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                val filtered = base.filterNot { it.id == id }
                homeLayoutRepository.setPlacements(filtered)
            } else {
                homeLayoutRepository.removePlacement(id)
            }
            if (target?.kind == PlacementKind.BUILT_IN_WIDGET && target.key == BuiltInWidgetKind.HERO_CLOCK.name) {
                val remainingClocks = base.count {
                    it.id != id && it.kind == PlacementKind.BUILT_IN_WIDGET && it.key == BuiltInWidgetKind.HERO_CLOCK.name
                }
                if (remainingClocks == 0 && settings.value.showHomeClock) {
                    settingsRepository.save(settings.value.copy(showHomeClock = false))
                }
            }
        }
    }

    fun addAppAtSlot(pkg: String, page: Int, col: Int, row: Int) {
        val s = settings.value
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.addPlacement(
                kind = PlacementKind.APP,
                key = pkg,
                spanCols = 1,
                spanRows = 1,
                gridCols = s.gridColumns,
                gridRows = s.gridRows,
                preferredPage = page,
                preferredCol = col,
                preferredRow = row,
            )
        }
    }

    fun mergeGridAppsIntoFolder(sourceId: String, targetId: String, defaultFolderName: String) {
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.mergeGridAppsIntoFolder(sourceId, targetId, defaultFolderName)
        }
    }

    fun addAppToFolderPlacement(pkg: String, folderPlacementId: String) {
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.addAppToFolderPlacement(pkg, folderPlacementId)
        }
    }

    fun createFolderFromDock(sourcePkg: String, targetSlotKey: String, defaultFolderName: String) {
        viewModelScope.launch {
            homeLayoutRepository.createFolderFromDockApps(sourcePkg, targetSlotKey, dockSlotKeys.value, defaultFolderName)
        }
    }

    fun moveDockSlot(slotKey: String, toIndex: Int) {
        val next = HomeOrderLogic.moveDockSlot(dockSlotKeys.value, slotKey, toIndex)
        viewModelScope.launch { homeLayoutRepository.setDock(next) }
    }

    fun toggleStackWidget(kindName: String) {
        viewModelScope.launch { homeLayoutRepository.toggleStackWidget(kindName) }
    }

    fun setWidgetBgOverride(idOrKind: String, override: WidgetBgOverride) {
        viewModelScope.launch { homeLayoutRepository.setWidgetBgOverride(idOrKind, override) }
    }

    fun cycleWidgetBgOverride(kindName: String) {
        viewModelScope.launch { homeLayoutRepository.cycleWidgetBgOverride(kindName) }
    }

    fun setWidgetSkinOverride(id: String, skin: WidgetSkin?) {
        viewModelScope.launch { homeLayoutRepository.setWidgetSkinOverride(id, skin) }
    }

    fun addHostWidgetId(widgetId: Int) {
        val s = settings.value
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.addHostWidgetId(widgetId, s.gridColumns, s.gridRows)
        }
    }

    fun removeHostWidgetId(widgetId: Int) {
        viewModelScope.launch { homeLayoutRepository.removeHostWidgetId(widgetId) }
    }

    fun createFolder(name: String, firstPkg: String) {
        val s = settings.value
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.createFolder(name, firstPkg, addToGrid = true, s.gridColumns, s.gridRows)
        }
    }

    fun addToFolder(folderId: String, pkg: String) {
        viewModelScope.launch { homeLayoutRepository.addToFolder(folderId, pkg) }
    }

    fun removeFromFolder(folderId: String, pkg: String) {
        viewModelScope.launch { homeLayoutRepository.removeFromFolder(folderId, pkg) }
    }

    fun renameFolder(folderId: String, newName: String) {
        viewModelScope.launch { homeLayoutRepository.renameFolder(folderId, newName) }
    }

    fun reorderFolderApps(folderId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { homeLayoutRepository.reorderFolderApps(folderId, fromIndex, toIndex) }
    }

    fun removeFromHome(pkg: String) {
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.removeFromHome(pkg, homeApps.value.map { it.packageName })
        }
    }

    fun addToHome(pkg: String) {
        val s = settings.value
        viewModelScope.launch {
            if (!layout.value.custom && layout.value.placements.isEmpty()) {
                homeLayoutRepository.setPlacements(effectivePlacements.value)
            }
            homeLayoutRepository.addToHome(pkg, homeApps.value.map { it.packageName }, s.gridColumns, s.gridRows)
        }
    }

    fun pinToDock(pkg: String) {
        viewModelScope.launch {
            homeLayoutRepository.pinToDock(
                pkg = pkg,
                currentDock = dockSlotKeys.value,
                maxSlots = settings.value.dockSize,
            )
        }
    }

    fun unpinFromDock(key: String) {
        viewModelScope.launch {
            homeLayoutRepository.unpinFromDock(key, dockSlotKeys.value)
        }
    }

    fun setCustomLabel(pkg: String, label: String?) {
        viewModelScope.launch { homeLayoutRepository.setCustomLabel(pkg, label) }
    }

    fun setCustomIcon(pkg: String, iconSpec: String?) {
        viewModelScope.launch { homeLayoutRepository.setCustomIcon(pkg, iconSpec) }
    }

    fun setQuickNote(note: String) {
        viewModelScope.launch { homeLayoutRepository.setQuickNote(note) }
    }

    fun setPhotoWidgetUri(placementId: String, uri: String?) {
        viewModelScope.launch { homeLayoutRepository.setPhotoWidgetUri(placementId, uri) }
    }

    fun hideApp(pkg: String) {
        viewModelScope.launch { homeLayoutRepository.hideApp(pkg) }
    }

    fun unhideApp(pkg: String) {
        viewModelScope.launch { homeLayoutRepository.unhideApp(pkg) }
    }

    fun unhideAll() {
        viewModelScope.launch { homeLayoutRepository.unhideAll() }
    }

    fun setCategoryOverride(pkg: String, category: AppCategory?) {
        viewModelScope.launch { homeLayoutRepository.setCategoryOverride(pkg, category) }
    }

    fun pushRecentSearch(query: String) {
        viewModelScope.launch { homeLayoutRepository.pushRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { homeLayoutRepository.clearRecentSearches() }
    }

    fun addWebShortcut(name: String, url: String) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isEmpty() || !WebShortcut.isPlausibleUrl(cleanUrl)) return
        val next = WebShortcuts.add(
            layout.value.webShortcuts,
            WebShortcut(id = WebShortcut.newId(cleanName), name = cleanName, url = cleanUrl),
        )
        viewModelScope.launch { homeLayoutRepository.saveWebShortcuts(next) }
    }

    fun updateWebShortcut(id: String, name: String, url: String) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isEmpty() || !WebShortcut.isPlausibleUrl(cleanUrl)) return
        val next = WebShortcuts.rename(layout.value.webShortcuts, id, cleanName, cleanUrl)
        viewModelScope.launch { homeLayoutRepository.saveWebShortcuts(next) }
    }

    fun removeWebShortcut(id: String) {
        val next = WebShortcuts.remove(layout.value.webShortcuts, id)
        viewModelScope.launch { homeLayoutRepository.saveWebShortcuts(next) }
    }

    fun openWebShortcut(context: Context, shortcut: WebShortcut) {
        val openUrl = shortcut.openUrl
        if (openUrl.isEmpty()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(openUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, context.getString(R.string.cant_open_link), Toast.LENGTH_SHORT).show()
        }
    }

    fun setHiddenPin(pin: String?) {
        viewModelScope.launch { homeLayoutRepository.setHiddenPin(pin) }
    }

    fun verifyHiddenPin(pin: String): Boolean =
        HomeOrderLogic.verifyPin(pin, layout.value.hiddenPinHash)

    fun resetHomeLayout() {
        val s = settings.value
        val curated = apps.value.filter { it.packageName !in layout.value.hidden }.map { it.packageName }
        viewModelScope.launch {
            homeLayoutRepository.resetToCurated(curated, s.gridColumns, s.gridRows)
        }
    }

    fun completeOnboarding(seedPackages: List<String>) {
        val s = settings.value
        viewModelScope.launch {
            if (seedPackages.isNotEmpty()) {
                val curated = HomeOrderLogic.seedCuratedHome(seedPackages, s.gridColumns, s.gridRows)
                homeLayoutRepository.setPlacements(curated, pageCount = 2)
            }
            settingsRepository.save(s.copy(onboardingCompleted = true))
        }
    }

    fun exportBackupJson(): String = BackupCodec.encode(
        TauncherBackup(settings = settings.value, layout = layout.value),
    )

    fun restoreBackup(backup: TauncherBackup) {
        viewModelScope.launch {
            settingsRepository.save(backup.settings)
            homeLayoutRepository.restore(backup.layout)
        }
    }

    fun launch(context: Context, packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(context, context.getString(R.string.cant_open_app), Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            context.startActivity(intent)
            viewModelScope.launch { homeLayoutRepository.recordAppLaunch(packageName) }
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.cant_open_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.getOrNull()
    }

    fun requestUninstall(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.getOrNull()
    }

    fun setIconSwipeAction(iconSwipeAction: IconSwipeAction) {
        viewModelScope.launch { settingsRepository.save(settings.value.copy(iconSwipeAction = iconSwipeAction)) }
    }
}
