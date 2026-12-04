package io.github.tbahsan.tauncher

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Bundle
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
import io.github.tbahsan.tauncher.data.TauncherBackup
import io.github.tbahsan.tauncher.theming.LauncherTheme
import io.github.tbahsan.tauncher.tile.BatteryTileService
import io.github.tbahsan.tauncher.ui.AppDrawerSheet
import io.github.tbahsan.tauncher.ui.ControlCenterSheet
import io.github.tbahsan.tauncher.ui.HomeScreen
import io.github.tbahsan.tauncher.ui.LauncherViewModel
import io.github.tbahsan.tauncher.ui.SettingsSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The one and only home screen activity.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Confirm-first SAF restore state (PROJECT.md §2 row 19).
        val pendingRestore = mutableStateOf<TauncherBackup?>(null)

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

        // SAF backup export — works with local storage, Google Drive, Proton Drive,
        // Nextcloud, OneDrive via the system picker; zero permissions, no INTERNET.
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

        // SAF backup import — parses on IO & shows a confirm-first preview dialog.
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
            var controlCenterOpen by remember { mutableStateOf(false) }

            LauncherTheme(settings = settings) {
                HomeScreen(
                    homeApps = viewModel.homeApps,
                    dockApps = viewModel.dockApps,
                    battery = viewModel.battery,
                    network = viewModel.network,
                    settings = settings,
                    onAppClick = { packageName -> viewModel.launch(this, packageName) },
                    onOpenDrawer = { drawerOpen = true },
                    onOpenSettings = { settingsOpen = true },
                    onOpenControlCenter = { controlCenterOpen = true },
                    onReorderHome = { order -> viewModel.commitHomeOrder(order) },
                    onRemoveFromHome = { pkg -> viewModel.removeFromHome(pkg) },
                    onUnpinDock = { pkg -> viewModel.unpinFromDock(pkg) },
                )

                if (drawerOpen) {
                    AppDrawerSheet(
                        apps = visibleDrawerApps,
                        hiddenApps = hiddenDrawerApps,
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
                        onAppInfo = { app -> viewModel.openAppInfo(this, app.packageName) },
                        onUninstall = { app -> viewModel.requestUninstall(this, app.packageName) },
                    )
                }

                if (controlCenterOpen) {
                    ControlCenterSheet(onDismiss = { controlCenterOpen = false })
                }

                if (settingsOpen) {
                    SettingsSheet(
                        settings = settings,
                        iconPacks = iconPacks,
                        homeCustom = homeCustom,
                        hasHiddenPin = layout.hiddenPinHash != null,
                        onDismiss = { settingsOpen = false },
                        onSave = { updated -> viewModel.saveSettings(updated) },
                        onPickWallpaper = {
                            pickWallpaper.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onExportBackup = { exportBackup.launch("tauncher-backup.json") },
                        onImportBackup = { importBackup.launch(arrayOf("application/json", "text/plain")) },
                        onAddQsTile = { requestAddBatteryTile() },
                        onSetHiddenPin = { pin -> viewModel.setHiddenPin(pin) },
                        onResetHome = { viewModel.resetHomeLayout() },
                    )
                }

                // Confirm-first SAF restore dialog.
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

    /** One-tap Android 13+ prompt to add Tauncher's Battery Quick Settings tile. */
    private fun requestAddBatteryTile() {
        val sbm = getSystemService(StatusBarManager::class.java) ?: return
        runCatching {
            sbm.requestAddTileService(
                ComponentName(this, BatteryTileService::class.java),
                getString(R.string.qs_battery_tile_label),
                Icon.createWithResource(this, R.drawable.ic_qs_battery),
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
}
