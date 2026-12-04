package io.github.tbahsan.tauncher.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppRepository
import io.github.tbahsan.tauncher.data.BackupCodec
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.HomeLayoutRepository
import io.github.tbahsan.tauncher.data.HomeOrderLogic
import io.github.tbahsan.tauncher.data.IconPackRepository
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.SettingsRepository
import io.github.tbahsan.tauncher.data.SystemStatusRepository
import io.github.tbahsan.tauncher.data.TauncherBackup
import io.github.tbahsan.tauncher.service.NotificationBadgeStore
import io.github.tbahsan.tauncher.theming.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds what the home screen, dock, and drawer show. Survives configuration
 * changes and listens for package installs/removals so the launcher stays
 * current without restarts.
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

    val iconPacks: StateFlow<List<InstalledIconPack>> = _iconPacks.asStateFlow()

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val layout: StateFlow<HomeLayout> = homeLayoutRepository.layout
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeLayout.AUTO)

    val apps: StateFlow<List<AppInfo>> = settingsRepository.settings
        .flatMapLatest { s ->
            _rawApps.map { raw -> iconPackRepository.applyTo(raw, s.iconPackPackage) }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeApps: StateFlow<List<AppInfo>> = combine(apps, layout) { all, lay ->
        HomeOrderLogic.resolve(all, lay) { it.packageName }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dockApps: StateFlow<List<AppInfo>> = combine(apps, layout, settings) { all, lay, s ->
        HomeOrderLogic.resolveDock(all, lay, s.dockSize) { it.packageName }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val visibleDrawerApps: StateFlow<List<AppInfo>> = combine(apps, layout, settings) { all, lay, s ->
        val visible = all.filter { it.packageName !in lay.hidden }
        HomeOrderLogic.sortDrawer(visible, s.drawerSort, { it.label }, { it.firstInstallTime })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenDrawerApps: StateFlow<List<AppInfo>> = combine(apps, layout) { all, lay ->
        all.filter { it.packageName in lay.hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeCustom: StateFlow<Boolean> = layout
        .map { it.custom || it.dock.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val battery: StateFlow<BatteryState> = statusRepository.battery
    val network: StateFlow<NetworkKind> = statusRepository.network
    val notificationCounts: StateFlow<Map<String, Int>> = NotificationBadgeStore.counts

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
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            application,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }.getOrNull()
        statusRepository.close()
    }

    fun reloadAppsAndPacks() {
        viewModelScope.launch(Dispatchers.IO) {
            iconPackRepository.clearCache()
            _rawApps.value = repository.loadLaunchableApps()
            _iconPacks.value = iconPackRepository.installedPacks()
        }
    }

    fun saveSettings(updated: LauncherSettings) {
        viewModelScope.launch { settingsRepository.save(updated) }
    }

    fun setWallpaperUri(uri: String?) {
        viewModelScope.launch { settingsRepository.setWallpaperUri(uri) }
    }

    fun setCustomFontPath(path: String?) {
        viewModelScope.launch { settingsRepository.setCustomFontPath(path) }
    }

    fun toggleStackWidget(kindName: String) {
        viewModelScope.launch { homeLayoutRepository.toggleStackWidget(kindName) }
    }

    fun cycleWidgetBgOverride(kindName: String) {
        viewModelScope.launch { homeLayoutRepository.cycleWidgetBgOverride(kindName) }
    }

    fun addHostWidgetId(widgetId: Int) {
        viewModelScope.launch { homeLayoutRepository.addHostWidgetId(widgetId) }
    }

    fun removeHostWidgetId(widgetId: Int) {
        viewModelScope.launch { homeLayoutRepository.removeHostWidgetId(widgetId) }
    }

    fun createFolder(name: String, firstPkg: String) {
        viewModelScope.launch { homeLayoutRepository.createFolder(name, firstPkg) }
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

    fun commitHomeOrder(order: List<String>) {
        viewModelScope.launch { homeLayoutRepository.commitOrder(order) }
    }

    fun removeFromHome(pkg: String) {
        viewModelScope.launch {
            homeLayoutRepository.removeFromHome(pkg, homeApps.value.map { it.packageName })
        }
    }

    fun addToHome(pkg: String) {
        viewModelScope.launch {
            homeLayoutRepository.addToHome(pkg, homeApps.value.map { it.packageName })
        }
    }

    fun pinToDock(pkg: String) {
        viewModelScope.launch {
            homeLayoutRepository.pinToDock(
                pkg = pkg,
                currentDock = dockApps.value.map { it.packageName },
                maxSlots = settings.value.dockSize,
            )
        }
    }

    fun unpinFromDock(pkg: String) {
        viewModelScope.launch {
            homeLayoutRepository.unpinFromDock(pkg, dockApps.value.map { it.packageName })
        }
    }

    fun hideApp(pkg: String) {
        viewModelScope.launch { homeLayoutRepository.hideApp(pkg) }
    }

    fun unhideApp(pkg: String) {
        viewModelScope.launch { homeLayoutRepository.unhideApp(pkg) }
    }

    fun setHiddenPin(pin: String?) {
        viewModelScope.launch { homeLayoutRepository.setHiddenPin(pin) }
    }

    fun verifyHiddenPin(pin: String): Boolean =
        HomeOrderLogic.verifyPin(pin, layout.value.hiddenPinHash)

    fun resetHomeLayout() {
        viewModelScope.launch { homeLayoutRepository.resetToAuto() }
    }

    /** Export current settings + layout as a `taunch/1` JSON string. */
    fun exportBackupJson(): String = BackupCodec.encode(
        TauncherBackup(settings = settings.value, layout = layout.value),
    )

    /** Restore a decoded `taunch/1` backup atomically. */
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
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, context.getString(R.string.cant_open_app), Toast.LENGTH_SHORT).show()
        }
    }

    /** Open Android's system App Info page (zero permissions). */
    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.getOrNull()
    }

    /** Hand off uninstall to Android's system confirmation dialog (zero permissions). */
    fun requestUninstall(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.getOrNull()
    }
}
