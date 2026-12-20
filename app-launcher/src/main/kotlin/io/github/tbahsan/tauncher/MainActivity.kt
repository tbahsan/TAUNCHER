package io.github.tbahsan.tauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.StatusBarManager
import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.location.LocationManager
import android.os.Bundle
import android.os.StrictMode
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.BackupCodec
import io.github.tbahsan.tauncher.data.DockSlotCodec
import io.github.tbahsan.tauncher.data.ShortcutHelper
import io.github.tbahsan.tauncher.data.TauncherBackup
import io.github.tbahsan.tauncher.service.TauncherLockService
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.LauncherTheme
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.SwipeDownAction
import io.github.tbahsan.tauncher.theming.calendar.PrayerSolarEngine
import io.github.tbahsan.tauncher.tile.BatteryTileService
import io.github.tbahsan.tauncher.tile.ControlCenterTileService
import io.github.tbahsan.tauncher.ui.AppDrawerOverlay
import io.github.tbahsan.tauncher.ui.ControlCenterOverlay
import io.github.tbahsan.tauncher.ui.CustomizeStudioSheet
import io.github.tbahsan.tauncher.ui.HomeScreen
import io.github.tbahsan.tauncher.ui.LauncherViewModel
import io.github.tbahsan.tauncher.ui.OnboardingOverlay
import io.github.tbahsan.tauncher.ui.SettingsSheet
import io.github.tbahsan.tauncher.ui.WidgetPickerSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/**
 * The one and only home screen activity (v0.4.0).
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
        val pendingPhotoWidgetId = mutableStateOf<String?>(null)
        val crashFile = File(filesDir, CRASH_FILE_NAME)

        val pickWidgetPhoto = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            val pid = pendingPhotoWidgetId.value
            pendingPhotoWidgetId.value = null
            if (uri != null && pid != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }.getOrNull()
                viewModel.setPhotoWidgetUri(pid, uri.toString())
            }
        }

        val requestCalendarPerm = registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (!granted) {
                Toast.makeText(this, getString(R.string.widget_agenda_grant), Toast.LENGTH_SHORT).show()
            }
        }

        val requestLocationPerm = registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted) {
                applyNearestBundledCityFromLocation()
            }
        }

        val requestPhonePerm = registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { _ ->
            viewModel.refreshSimStatus()
        }

        val pickWallpaper = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }.getOrNull()
                viewModel.setWallpaperUri(uri.toString())
                if (viewModel.settings.value.syncLockWallpaper) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        runCatching {
                            contentResolver.openInputStream(uri)?.use { stream ->
                                WallpaperManager.getInstance(this@MainActivity)
                                    .setStream(stream, null, true, WallpaperManager.FLAG_LOCK)
                            }
                        }
                    }
                }
            }
        }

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
            val sysDark = isSystemInDarkTheme()
            LaunchedEffect(sysDark) { viewModel.setSystemDarkTheme(sysDark) }

            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val layout by viewModel.layout.collectAsStateWithLifecycle()
            val webShortcuts by viewModel.webShortcuts.collectAsStateWithLifecycle()
            val livePlacements by viewModel.effectivePlacements.collectAsStateWithLifecycle()
            
            val liveHome by viewModel.homeApps.collectAsStateWithLifecycle()
            val liveDockKeys by viewModel.dockSlotKeys.collectAsStateWithLifecycle()
            val allApps by viewModel.apps.collectAsStateWithLifecycle()
            val visibleDrawerApps by viewModel.visibleDrawerApps.collectAsStateWithLifecycle()
            val recentApps by viewModel.recentOrSuggestedApps.collectAsStateWithLifecycle()
            val hiddenDrawerApps by viewModel.hiddenDrawerApps.collectAsStateWithLifecycle()
            val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
            val homeCustom by viewModel.homeCustom.collectAsStateWithLifecycle()

            val homeKeys = remember(liveHome) { liveHome.map { it.packageName }.toSet() }
            val dockKeys = remember(liveDockKeys) {
                liveDockKeys.filterNot { DockSlotCodec.isFolder(it) }.toSet()
            }

            var editMode by remember { mutableStateOf(false) }
            var drawerOpen by remember { mutableStateOf(false) }
            var focusDrawerSearch by remember { mutableStateOf(false) }
            var isPullingDrawer by remember { mutableStateOf(false) }
            var pullFraction by remember { mutableFloatStateOf(0f) }

            var controlCenterOpen by openControlCenterTrigger
            var customizeStudioOpen by remember { mutableStateOf(false) }
            var customizeStudioTab by remember { mutableIntStateOf(0) }
            var widgetPickerOpen by remember { mutableStateOf(false) }
            var settingsOpen by remember { mutableStateOf(false) }
            var forceOnboarding by remember { mutableStateOf(false) }
            var externalDragApp by remember { mutableStateOf<Pair<AppInfo, Offset>?>(null) }

            val showOnboarding = !settings.onboardingCompleted || forceOnboarding

            val density = LocalDensity.current
            val pullSpanPx = with(density) { 260.dp.toPx() }
            val reduceMotion = remember {
                runCatching {
                    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                }.getOrDefault(false)
            }
            val drawerAnimMs = MotionTokens.durationMs(MotionTokens.DRAWER_MS, settings.motionScale, reduceMotion)
            val animatedDrawerFrac by animateFloatAsState(
                targetValue = if (drawerOpen) 1f else pullFraction,
                animationSpec = tween(durationMillis = if (isPullingDrawer) 0 else drawerAnimMs),
                label = "drawerFraction",
            )
            val effectiveDrawerFrac = if (isPullingDrawer) pullFraction else animatedDrawerFrac

            fun lockScreen() {
                if (!TauncherLockService.lockScreenNow()) {
                    Toast.makeText(this, getString(R.string.lock_service_prompt), Toast.LENGTH_SHORT).show()
                    runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                }
            }

            fun performSwipeDown() {
                when (settings.swipeDownAction) {
                    SwipeDownAction.NONE -> Unit
                    SwipeDownAction.CONTROL_CENTER -> controlCenterOpen = true
                    SwipeDownAction.NOTIFICATION_SHADE -> expandNotificationShade()
                    SwipeDownAction.DRAWER_SEARCH -> {
                        focusDrawerSearch = true
                        drawerOpen = true
                    }
                }
            }

            BackHandler(
                enabled = widgetPickerOpen || settingsOpen || customizeStudioOpen || controlCenterOpen || drawerOpen || editMode,
            ) {
                when {
                    widgetPickerOpen -> widgetPickerOpen = false
                    settingsOpen -> settingsOpen = false
                    customizeStudioOpen -> customizeStudioOpen = false
                    controlCenterOpen -> controlCenterOpen = false
                    drawerOpen -> {
                        drawerOpen = false
                        pullFraction = 0f
                    }
                    editMode -> editMode = false
                }
            }

            LauncherTheme(settings = settings) {
                HomeScreen(
                    placements = viewModel.effectivePlacements,
                    dockSlotKeys = viewModel.dockSlotKeys,
                    homeApps = viewModel.homeApps,
                    allApps = viewModel.apps,
                    installedPacks = viewModel.iconPacks,
                    notificationCounts = viewModel.notificationCounts,
                    notificationPreviews = viewModel.notificationPreviews,
                    battery = viewModel.battery,
                    network = viewModel.network,
                    simSlots = viewModel.simSlots,
                    hasPhonePermission = viewModel.hasPhonePermission,
                    settings = settings,
                    layout = layout,
                    editMode = editMode,
                    studioActive = customizeStudioOpen,
                    overlayActive = controlCenterOpen || settingsOpen || widgetPickerOpen || showOnboarding,
                    drawerPullFraction = effectiveDrawerFrac,
                    externalDragApp = externalDragApp,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    onSetEditMode = { editMode = it },
                    onRequestPhonePermission = { requestPhonePerm.launch(Manifest.permission.READ_PHONE_STATE) },
                    onDrawerPullDelta = { deltaUp ->
                        isPullingDrawer = true
                        pullFraction = (pullFraction + deltaUp / pullSpanPx).coerceIn(0f, 1f)
                    },
                    onDrawerPullRelease = {
                        isPullingDrawer = false
                        if (pullFraction > 0.18f) {
                            focusDrawerSearch = false
                            drawerOpen = true
                        }
                        pullFraction = 0f
                    },
                    onConsumeExternalDrag = { externalDragApp = null },
                    onAppClick = { pkg ->
                        if (pkg == packageName) {
                            customizeStudioTab = 0
                            customizeStudioOpen = true
                        } else {
                            viewModel.launch(this, pkg)
                        }
                    },
                    onOpenDrawer = { focusSearch ->
                        focusDrawerSearch = focusSearch
                        drawerOpen = true
                    },
                    onSwipeDown = { performSwipeDown() },
                    onOpenCustomizeStudio = { tab ->
                        customizeStudioTab = tab
                        editMode = false
                        customizeStudioOpen = true
                    },
                    onOpenWidgetPicker = { widgetPickerOpen = true },
                    onOpenWallpaperPicker = {
                        pickWallpaper.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onOpenAdvancedSettings = { settingsOpen = true },
                    onMovePlacement = { id, p, c, r -> viewModel.movePlacement(id, p, c, r) },
                    onResizePlacement = { id, c, r, w, h -> viewModel.resizePlacement(id, c, r, w, h) },
                    onRemovePlacement = { id ->
                        val removed = livePlacements.firstOrNull { it.id == id }
                        if (removed?.kind?.name == "HOST_WIDGET") {
                            removed.key.toIntOrNull()?.let { wid ->
                                runCatching { appWidgetHost?.deleteAppWidgetId(wid) }
                            }
                        }
                        viewModel.removePlacement(id)
                    },
                    onAddAppAtSlot = { pkg, p, c, r -> viewModel.addAppAtSlot(pkg, p, c, r) },
                    onMergeGridIntoFolder = { sId, tId, defName -> viewModel.mergeGridAppsIntoFolder(sId, tId, defName) },
                    onAddToFolderPlacement = { pkg, fPid -> viewModel.addAppToFolderPlacement(pkg, fPid) },
                    onCreateFolderFromDock = { sPkg, tSlot, defName -> viewModel.createFolderFromDock(sPkg, tSlot, defName) },
                    onMoveDockSlot = { sk, idx -> viewModel.moveDockSlot(sk, idx) },
                    onSetPageCount = { count -> viewModel.setPageCount(count) },
                    onRemoveFromHome = { pkg -> viewModel.removeFromHome(pkg) },
                    onPinToDock = { pkg -> viewModel.pinToDock(pkg) },
                    onUnpinDock = { key -> viewModel.unpinFromDock(key) },
                    onOpenAppInfo = { pkg -> viewModel.openAppInfo(this, pkg) },
                    onUninstallApp = { pkg -> viewModel.requestUninstall(this, pkg) },
                    onLaunchShortcut = { item -> ShortcutHelper.launchShortcut(this, item) },
                    onCreateFolder = { name, pkg -> viewModel.createFolder(name, pkg) },
                    onAddToFolder = { fid, pkg -> viewModel.addToFolder(fid, pkg) },
                    onRemoveFromFolder = { fid, pkg -> viewModel.removeFromFolder(fid, pkg) },
                    onRenameFolder = { fid, newName -> viewModel.renameFolder(fid, newName) },
                    onReorderFolderApps = { fid, f, t -> viewModel.reorderFolderApps(fid, f, t) },
                    onSaveAppEdits = { pkg, lbl, ic ->
                        viewModel.setCustomLabel(pkg, lbl)
                        viewModel.setCustomIcon(pkg, ic)
                    },
                    onSetCategoryOverride = { pkg, cat -> viewModel.setCategoryOverride(pkg, cat) },
                    loadPackDrawables = { packPkg -> viewModel.loadPackDrawables(packPkg) },
                    onDoubleTapAction = {
                        when (settings.doubleTapAction) {
                            DoubleTapAction.LOCK_SCREEN -> lockScreen()
                            DoubleTapAction.OPEN_DRAWER -> { focusDrawerSearch = false; drawerOpen = true }
                            DoubleTapAction.CONTROL_CENTER -> controlCenterOpen = true
                            DoubleTapAction.NOTIFICATION_SHADE -> expandNotificationShade()
                            DoubleTapAction.DRAWER_SEARCH -> { focusDrawerSearch = true; drawerOpen = true }
                            DoubleTapAction.SETTINGS -> { customizeStudioTab = 0; customizeStudioOpen = true }
                            DoubleTapAction.NONE -> Unit
                        }
                    },
                    onSetWidgetBgOverride = { id, ov -> viewModel.setWidgetBgOverride(id, ov) },
                    onSetWidgetSkinOverride = { id, sk -> viewModel.setWidgetSkinOverride(id, sk) },
                    onSaveQuickNote = { note -> viewModel.setQuickNote(note) },
                    onRequestCalendarPermission = { requestCalendarPerm.launch(Manifest.permission.READ_CALENDAR) },
                    onPickPhotoForWidget = { pid ->
                        pendingPhotoWidgetId.value = pid
                        pickWidgetPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onOpenNotificationAccess = {
                        runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    },
                )

                // Interactive App Drawer (renders while open or being pulled up)
                if (drawerOpen || effectiveDrawerFrac > 0.02f) {
                    AppDrawerOverlay(
                        openFraction = effectiveDrawerFrac,
                        apps = visibleDrawerApps,
                        recentApps = recentApps,
                        hiddenApps = hiddenDrawerApps,
                        folders = layout.folders,
                        installedPacks = iconPacks,
                        customLabels = layout.customLabels,
                        customIcons = layout.customIcons,
                        launchCounts = layout.launchCounts,
                        recentSearches = layout.recentSearches,
                        webShortcuts = layout.webShortcuts,
                        categoryOverrides = layout.categoryOverrides,
                        notificationCounts = viewModel.notificationCounts,
                        notificationPreviews = viewModel.notificationPreviews,
                        hasHiddenPin = layout.hiddenPinHash != null,
                        homeKeys = homeKeys,
                        dockKeys = dockKeys,
                        settings = settings,
                        focusSearchImmediately = focusDrawerSearch,
                        onDismiss = {
                            drawerOpen = false
                            pullFraction = 0f
                            focusDrawerSearch = false
                        },
                        onAppClick = { pkg ->
                            drawerOpen = false
                            pullFraction = 0f
                            if (pkg == packageName) {
                                customizeStudioTab = 0
                                customizeStudioOpen = true
                            } else {
                                viewModel.launch(this, pkg)
                            }
                        },
                        onDragOutToHome = { app, ptr ->
                            drawerOpen = false
                            pullFraction = 0f
                            externalDragApp = app to ptr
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
                        onAddToFolder = { fid, pkg -> viewModel.addToFolder(fid, pkg) },
                        onSaveAppEdits = { pkg, lbl, ic ->
                            viewModel.setCustomLabel(pkg, lbl)
                            viewModel.setCustomIcon(pkg, ic)
                        },
                        onSetCategoryOverride = { pkg, cat -> viewModel.setCategoryOverride(pkg, cat) },
                        onPushRecentSearch = { q -> viewModel.pushRecentSearch(q) },
                        onClearRecentSearches = { viewModel.clearRecentSearches() },
                        onOpenWebShortcut = { sc -> viewModel.openWebShortcut(this, sc) },
                        loadPackDrawables = { packPkg -> viewModel.loadPackDrawables(packPkg) },
                        onAppInfo = { app -> viewModel.openAppInfo(this, app.packageName) },
                        onUninstall = { app -> viewModel.requestUninstall(this, app.packageName) },
                        onOpenSettings = { settingsOpen = true },
                        onOpenCustomize = { customizeStudioOpen = true },
                        onOpenControlCenter = { controlCenterOpen = true },
                    )
                }

                if (controlCenterOpen) {
                    ControlCenterOverlay(
                        settings = settings,
                        battery = viewModel.battery,
                        onDismiss = { controlCenterOpen = false },
                        onSaveSettings = { updated -> viewModel.saveSettings(updated) },
                        onOpenCustomize = {
                            customizeStudioTab = 0
                            customizeStudioOpen = true
                        },
                        onOpenAdvancedSettings = { settingsOpen = true },
                        onLockScreen = { lockScreen() },
                    )
                }

                if (customizeStudioOpen) {
                    CustomizeStudioSheet(
                        settings = settings,
                        iconPacks = iconPacks,
                        webShortcuts = layout.webShortcuts,
                        initialTab = customizeStudioTab,
                        onDismiss = { customizeStudioOpen = false },
                        onSave = { updated -> viewModel.saveSettings(updated) },
                        onAddWebShortcut = { n, u -> viewModel.addWebShortcut(n, u) },
                        onUpdateWebShortcut = { id, n, u -> viewModel.updateWebShortcut(id, n, u) },
                        onRemoveWebShortcut = { id -> viewModel.removeWebShortcut(id) },
                        onPickWallpaper = {
                            pickWallpaper.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCustomFont = {
                            pickCustomFont.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream"))
                        },
                        onRequestLocationPermission = {
                            requestLocationPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        onOpenAdvancedSettings = { settingsOpen = true },
                    )
                }

                if (widgetPickerOpen) {
                    WidgetPickerSheet(
                        maxCols = settings.gridColumns,
                        onDismiss = { widgetPickerOpen = false },
                        onAddBuiltInWidget = { kind, cols, rows ->
                            viewModel.addBuiltInWidget(kind.name, cols, rows)
                            if (kind.name == "AGENDA") {
                                requestCalendarPerm.launch(Manifest.permission.READ_CALENDAR)
                            }
                        },
                        onAddSystemWidget = {
                            val host = appWidgetHost ?: return@WidgetPickerSheet
                            val id = host.allocateAppWidgetId()
                            val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                            }
                            runCatching { pickSystemWidget.launch(pickIntent) }.onFailure {
                                host.deleteAppWidgetId(id)
                            }
                        },
                    )
                }

                if (settingsOpen) {
                    SettingsSheet(
                        settings = settings,
                        homeCustom = homeCustom,
                        hasHiddenPin = layout.hiddenPinHash != null,
                        webShortcuts = webShortcuts,
                        hiddenApps = hiddenDrawerApps,
                        hasCrashLog = crashFile.exists(),
                        onDismiss = { settingsOpen = false },
                        onSave = { updated -> viewModel.saveSettings(updated) },
                        onOpenCustomizeStudio = {
                            customizeStudioTab = 0
                            customizeStudioOpen = true
                        },
                        onExportBackup = { exportBackup.launch("tauncher-backup.json") },
                        onImportBackup = { importBackup.launch(arrayOf("application/json", "text/plain")) },
                        onAddQsTile = {
                            requestAddTile(BatteryTileService::class.java, R.string.qs_battery_tile_label, R.drawable.ic_qs_battery)
                        },
                        onAddCcTile = {
                            requestAddTile(ControlCenterTileService::class.java, R.string.qs_cc_tile_label, R.drawable.ic_qs_control_center)
                        },
                        onOpenNotificationAccess = {
                            runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        },
                        onOpenAccessibilitySettings = {
                            runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        },
                        onSetHiddenPin = { pin -> viewModel.setHiddenPin(pin) },
                        onUnhideApp = { pkg -> viewModel.unhideApp(pkg) },
                        onUnhideAll = { viewModel.unhideAll() },
                        onVerifyPin = { pin -> viewModel.verifyHiddenPin(pin) },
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
                        onRerunOnboarding = { forceOnboarding = true },
                        onResetHome = { viewModel.resetHomeLayout() },
                    onAddWebShortcut = { name, url -> viewModel.addWebShortcut(name, url) },
                    onUpdateWebShortcut = { id, name, url -> viewModel.updateWebShortcut(id, name, url) },
                    onRemoveWebShortcut = { id -> viewModel.removeWebShortcut(id) },
                    onClearRecentSearches = { viewModel.clearRecentSearches() },
                    onSetIconSwipeAction = { viewModel.setIconSwipeAction(it) },
                    )
                }

                if (showOnboarding) {
                    OnboardingOverlay(
                        settings = settings,
                        allApps = allApps,
                        onSaveSettings = { updated -> viewModel.saveSettings(updated) },
                        onFinish = { seedPkgs ->
                            forceOnboarding = false
                            viewModel.completeOnboarding(seedPkgs)
                        },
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
                                    backup.layout.placements.size.takeIf { it > 0 } ?: backup.layout.order.size,
                                    backup.layout.dock.size,
                                    backup.layout.hidden.size,
                                ),
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.restoreBackup(backup)
                                pendingRestore.value = null
                                Toast.makeText(this@MainActivity, getString(R.string.backup_restored), Toast.LENGTH_SHORT).show()
                            }) { Text(stringResource(R.string.restore)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingRestore.value = null }) { Text(stringResource(R.string.cancel)) }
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

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun expandNotificationShade() {
        val ok = runCatching {
            val sbService = getSystemService("statusbar") ?: return@runCatching false
            val cls = Class.forName("android.app.StatusBarManager")
            cls.getMethod("expandNotificationsPanel").invoke(sbService)
            true
        }.getOrDefault(false)
        if (!ok) {
            openControlCenterTrigger.value = true
        }
    }

    @SuppressLint("MissingPermission")
    private fun applyNearestBundledCityFromLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val lm = getSystemService(LocationManager::class.java) ?: return
        val loc = runCatching {
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }.getOrNull() ?: return

        val nearest = PrayerSolarEngine.BUNDLED_CITIES.minByOrNull { c ->
            abs(c.latitude - loc.latitude) + abs(c.longitude - loc.longitude)
        } ?: return
        val cur = viewModel.settings.value
        viewModel.saveSettings(cur.copy(prayerCityId = nearest.id, useGpsForPrayer = true))
        Toast.makeText(this, "${nearest.name} selected", Toast.LENGTH_SHORT).show()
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
