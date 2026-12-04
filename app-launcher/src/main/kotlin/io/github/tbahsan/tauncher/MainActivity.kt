package io.github.tbahsan.tauncher

import android.app.Activity
import android.app.StatusBarManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Bundle
import android.os.StrictMode
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.tbahsan.tauncher.data.BackupCodec
import io.github.tbahsan.tauncher.data.ShortcutHelper
import io.github.tbahsan.tauncher.data.TauncherBackup
import io.github.tbahsan.tauncher.service.TauncherLockService
import io.github.tbahsan.tauncher.theming.LauncherTheme
import io.github.tbahsan.tauncher.tile.BatteryTileService
import io.github.tbahsan.tauncher.tile.ControlCenterTileService
import io.github.tbahsan.tauncher.ui.AppDrawerSheet
import io.github.tbahsan.tauncher.ui.ControlCenterSheet
import io.github.tbahsan.tauncher.ui.HomeScreen
import io.github.tbahsan.tauncher.ui.LauncherViewModel
import io.github.tbahsan.tauncher.ui.SettingsSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The one and only home screen activity.
 */
class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_CONTROL_CENTER = "io.github.tbahsan.tauncher.OPEN_CONTROL_CENTER"
        private const val APPWIDGET_HOST_ID = 0x544155
        private const val CRASH_FILE_NAME = "last_crash.txt"
    }

    private val viewModel: LauncherViewModel by viewModels()
    private var appWidgetHost: AppWidgetHost? = null
    private var appWidgetManager: AppWidgetManager? = null
    private val openControlCenterTrigger = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .build(),
            )
        }
        installCrashRecorder()

        appWidgetManager = runCatching { AppWidgetManager.getInstance(applicationContext) }.getOrNull()
        appWidgetHost = runCatching { AppWidgetHost(applicationContext, APPWIDGET_HOST_ID) }.getOrNull()

        if (intent?.getBooleanExtra(EXTRA_OPEN_CONTROL_CENTER, false) == true) {
            openControlCenterTrigger.value = true
        }

        val pendingRestore = mutableStateOf<TauncherBackup?>(null)
        val crashFile = File(filesDir, CRASH_FILE_NAME)

        val pickWallpaper = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }.getOrNull()
                viewModel.setWallpaperUri(uri.toString())
            }
        }

        // User-installed custom font via SAF (PROJECT.md §2 row 28 — zero permissions).
        val pickCustomFont = registerForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(filesDir, "user_font.ttf")
                        val input = contentResolver.openInputStream(uri) ?: error("Null font stream")
                        input.use { src -> dest.outputStream().use { dst -> src.copyTo(dst) } }
                        Typeface.createFromFile(dest)
                        dest.absolutePath
                    }.getOrNull()
                }
                if (savedPath != null) {
                    viewModel.setCustomFontPath(savedPath)
                    Toast.makeText(this@MainActivity, getString(R.string.font_saved), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, getString(R.string.font_invalid), Toast.LENGTH_SHORT).show()
                }
            }
        }

        val configureSystemWidget = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                ?: AppWidgetManager.INVALID_APPWIDGET_ID
            if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                viewModel.addHostWidgetId(widgetId)
            } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
            }
        }

        val pickSystemWidget = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                ?: AppWidgetManager.INVALID_APPWIDGET_ID
            if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val info = runCatching { appWidgetManager?.getAppWidgetInfo(widgetId) }.getOrNull()
                if (info?.configure != null) {
                    val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                        component = info.configure
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    runCatching { configureSystemWidget.launch(cfgIntent) }.onFailure {
                        viewModel.addHostWidgetId(widgetId)
                    }
                } else {
                    viewModel.addHostWidgetId(widgetId)
                }
            } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
            }
        }

        val exportBackup = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri == null) return@registerForActivityResult
            val json = viewModel.exportBackupJson()
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val out = contentResolver.openOutputStream(uri) ?: error("Null output stream")
                        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                }
                Toast.makeText(
                    this@MainActivity,
                    getString(if (ok) R.string.backup_exported else R.string.backup_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

        val importBackup = registerForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Unreadable file")
                        BackupCodec.decode(raw).getOrThrow()
                    }.getOrNull()
                }
                if (decoded != null) {
                    pendingRestore.value = decoded
                } else {
                    Toast.makeText(this@MainActivity, getString(R.string.backup_invalid), Toast.LENGTH_SHORT).show()
                }
            }
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val layout by viewModel.layout.collectAsStateWithLifecycle()
            val liveHome by viewModel.homeApps.collectAsStateWithLifecycle()
            val liveDock by viewModel.dockApps.collectAsStateWithLifecycle()
            val visibleDrawerApps by viewModel.visibleDrawerApps.collectAsStateWithLifecycle()
            val hiddenDrawerApps by viewModel.hiddenDrawerApps.collectAsStateWithLifecycle()
            val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
            val homeCustom by viewModel.homeCustom.collectAsStateWithLifecycle()

            val homeKeys = remember(liveHome) { liveHome.map { it.packageName }.toSet() }
            val dockKeys = remember(liveDock) { liveDock.map { it.packageName }.toSet() }

            var drawerOpen by remember { mutableStateOf(false) }
            var settingsOpen by remember { mutableStateOf(false) }
            var controlCenterOpen by openControlCenterTrigger

            LauncherTheme(settings = settings) {
                HomeScreen(
                    homeApps = viewModel.homeApps,
                    dockApps = viewModel.dockApps,
                    allApps = viewModel.apps,
                    notificationCounts = viewModel.notificationCounts,
                    battery = viewModel.battery,
                    network = viewModel.network,
                    settings = settings,
                    layout = layout,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    onAppClick = { packageName -> viewModel.launch(this, packageName) },
                    onOpenDrawer = { drawerOpen = true },
                    onOpenSettings = { settingsOpen = true },
                    onOpenControlCenter = { controlCenterOpen = true },
                    onReorderHome = { order -> viewModel.commitHomeOrder(order) },
                    onRemoveFromHome = { pkg -> viewModel.removeFromHome(pkg) },
                    onPinToDock = { pkg -> viewModel.pinToDock(pkg) },
                    onUnpinDock = { pkg -> viewModel.unpinFromDock(pkg) },
                    onOpenAppInfo = { pkg -> viewModel.openAppInfo(this, pkg) },
                    onUninstallApp = { pkg -> viewModel.requestUninstall(this, pkg) },
                    onLaunchShortcut = { item -> ShortcutHelper.launchShortcut(this, item) },
                    onCreateFolder = { name, pkg -> viewModel.createFolder(name, pkg) },
                    onAddToFolder = { folderId, pkg -> viewModel.addToFolder(folderId, pkg) },
                    onRemoveFromFolder = { folderId, pkg -> viewModel.removeFromFolder(folderId, pkg) },
                    onRenameFolder = { folderId, newName -> viewModel.renameFolder(folderId, newName) },
                    onDoubleTapLock = {
                        if (!TauncherLockService.lockScreenNow()) {
                            Toast.makeText(this, getString(R.string.lock_service_prompt), Toast.LENGTH_SHORT).show()
                            runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        }
                    },
                    onCycleWidgetBg = { kind -> viewModel.cycleWidgetBgOverride(kind) },
                    onRemoveHostWidget = { widgetId ->
                        runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
                        viewModel.removeHostWidgetId(widgetId)
                    },
                )

                if (drawerOpen) {
                    AppDrawerSheet(
                        apps = visibleDrawerApps,
                        hiddenApps = hiddenDrawerApps,
                        folders = layout.folders,
                        notificationCounts = viewModel.notificationCounts,
                        hasHiddenPin = layout.hiddenPinHash != null,
                        homeKeys = homeKeys,
                        dockKeys = dockKeys,
                        settings = settings,
                        onDismiss = { drawerOpen = false },
                        onAppClick = { packageName ->
                            drawerOpen = false
                            viewModel.launch(this, packageName)
                        },
                        onChangeSort = { sort -> viewModel.saveSettings(settings.copy(drawerSort = sort)) },
                        onAddToHome = { app -> viewModel.addToHome(app.packageName) },
                        onRemoveFromHome = { app -> viewModel.removeFromHome(app.packageName) },
                        onPinDock = { app -> viewModel.pinToDock(app.packageName) },
                        onUnpinDock = { app -> viewModel.unpinFromDock(app.packageName) },
                        onHideApp = { app -> viewModel.hideApp(app.packageName) },
                        onUnhideApp = { app -> viewModel.unhideApp(app.packageName) },
                        onVerifyPin = { pin -> viewModel.verifyHiddenPin(pin) },
                        onLaunchShortcut = { item ->
                            drawerOpen = false
                            ShortcutHelper.launchShortcut(this, item)
                        },
                        onCreateFolder = { name, pkg -> viewModel.createFolder(name, pkg) },
                        onAddToFolder = { folderId, pkg -> viewModel.addToFolder(folderId, pkg) },
                        onAppInfo = { app -> viewModel.openAppInfo(this, app.packageName) },
                        onUninstall = { app -> viewModel.requestUninstall(this, app.packageName) },
                        onOpenSettings = { settingsOpen = true },
                        onOpenControlCenter = { controlCenterOpen = true },
                    )
                }

                if (controlCenterOpen) {
                    ControlCenterSheet(onDismiss = { controlCenterOpen = false })
                }

                if (settingsOpen) {
                    SettingsSheet(
                        settings = settings,
                        layout = layout,
                        iconPacks = iconPacks,
                        homeCustom = homeCustom,
                        hasHiddenPin = layout.hiddenPinHash != null,
                        hasCrashLog = crashFile.exists(),
                        onDismiss = { settingsOpen = false },
                        onSave = { updated -> viewModel.saveSettings(updated) },
                        onPickWallpaper = {
                            pickWallpaper.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onPickCustomFont = {
                            pickCustomFont.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream"))
                        },
                        onToggleStackWidget = { kindName -> viewModel.toggleStackWidget(kindName) },
                        onAddSystemWidget = {
                            val host = appWidgetHost ?: return@SettingsSheet
                            val id = host.allocateAppWidgetId()
                            val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                            }
                            runCatching { pickSystemWidget.launch(pickIntent) }.onFailure {
                                host.deleteAppWidgetId(id)
                            }
                        },
                        onExportBackup = { exportBackup.launch("tauncher-backup.json") },
                        onImportBackup = { importBackup.launch(arrayOf("application/json", "text/plain")) },
                        onAddQsTile = {
                            requestAddTile(
                                BatteryTileService::class.java,
                                R.string.qs_battery_tile_label,
                                R.drawable.ic_qs_battery,
                            )
                        },
                        onAddCcTile = {
                            requestAddTile(
                                ControlCenterTileService::class.java,
                                R.string.qs_cc_tile_label,
                                R.drawable.ic_qs_control_center,
                            )
                        },
                        onOpenNotificationAccess = {
                            runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        },
                        onOpenAccessibilitySettings = {
                            runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        },
                        onSetHiddenPin = { pin -> viewModel.setHiddenPin(pin) },
                        onCopyCrash = {
                            lifecycleScope.launch {
                                val text = withContext(Dispatchers.IO) {
                                    runCatching { crashFile.readText() }.getOrNull()
                                }
                                if (!text.isNullOrBlank()) {
                                    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                                        ClipData.newPlainText("Tauncher Crash", text),
                                    )
                                    Toast.makeText(this@MainActivity, getString(R.string.crash_copied), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onResetHome = { viewModel.resetHomeLayout() },
                    )
                }

                pendingRestore.value?.let { backup ->
                    AlertDialog(
                        onDismissRequest = { pendingRestore.value = null },
                        title = { Text(stringResource(R.string.backup_restore_title)) },
                        text = {
                            Text(
                                stringResource(
                                    R.string.backup_restore_summary,
                                    backup.settings.gridColumns,
                                    backup.layout.order.size,
                                    backup.layout.dock.size,
                                    backup.layout.hidden.size,
                                ),
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.restoreBackup(backup)
                                pendingRestore.value = null
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.backup_restored),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }) {
                                Text(stringResource(R.string.restore))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingRestore.value = null }) {
                                Text(stringResource(R.string.cancel))
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost?.startListening() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost?.stopListening() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_CONTROL_CENTER, false)) {
            openControlCenterTrigger.value = true
        }
    }

    private fun requestAddTile(serviceClass: Class<*>, labelRes: Int, iconRes: Int) {
        val sbm = getSystemService(StatusBarManager::class.java) ?: return
        runCatching {
            sbm.requestAddTileService(
                ComponentName(this, serviceClass),
                getString(labelRes),
                Icon.createWithResource(this, iconRes),
                mainExecutor,
            ) { resultCode ->
                val msg = if (resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                    resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                ) {
                    R.string.qs_tile_added
                } else {
                    R.string.qs_tile_not_added
                }
                Toast.makeText(this, getString(msg), Toast.LENGTH_SHORT).show()
            }
        }.getOrNull()
    }

    /** Zero-network local crash recorder for user clipboard triage (PROJECT.md §12 G6). */
    private fun installCrashRecorder() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        val file = File(filesDir, CRASH_FILE_NAME)
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                file.writeText("${thread.name}: ${throwable.stackTraceToString()}")
            }
            prev?.uncaughtException(thread, throwable)
        }
    }
}
