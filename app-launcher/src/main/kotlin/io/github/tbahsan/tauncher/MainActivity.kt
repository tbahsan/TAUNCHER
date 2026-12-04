package io.github.tbahsan.tauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.tbahsan.tauncher.data.SettingsRepository
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.LauncherTheme
import io.github.tbahsan.tauncher.ui.AppDrawerSheet
import io.github.tbahsan.tauncher.ui.HomeScreen
import io.github.tbahsan.tauncher.ui.LauncherViewModel
import io.github.tbahsan.tauncher.ui.SettingsSheet
import kotlinx.coroutines.launch

/**
 * The one and only home screen.
 *
 * The HOME + DEFAULT intent filter in AndroidManifest.xml is what makes this
 * activity a launcher candidate — everything else is just Compose UI.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val settingsRepository by lazy { SettingsRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Draw behind the status & navigation bars (mandatory on modern Android anyway).
        enableEdgeToEdge()

        // Wallpaper Layer 1: the system Photo Picker — zero permissions, the
        // user grants access per pick, and we persist the read grant so the
        // wallpaper survives reboots. (PROJECT.md §9: no storage permission, ever.)
        val pickWallpaper = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                lifecycleScope.launch { settingsRepository.setWallpaperUri(uri.toString()) }
            }
        }

        setContent {
            // Settings flow → any change by the user recomposes the whole UI.
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = LauncherSettings(),
            )
            val scope = rememberCoroutineScope()

            var drawerOpen by remember { mutableStateOf(false) }
            var settingsOpen by remember { mutableStateOf(false) }

            // Collected once at the root; both screens read the same list.
            val liveApps by viewModel.apps.collectAsStateWithLifecycle()

            // Installed icon packs for the settings sheet (increment #2).
            val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()

            LauncherTheme(settings = settings) {
                HomeScreen(
                    apps = viewModel.apps,
                    battery = viewModel.battery,
                    network = viewModel.network,
                    settings = settings,
                    onAppClick = { packageName -> viewModel.launch(this, packageName) },
                    onOpenDrawer = { drawerOpen = true },
                    onOpenSettings = { settingsOpen = true },
                )

                if (drawerOpen) {
                    AppDrawerSheet(
                        apps = liveApps,
                        onAppClick = { packageName ->
                            drawerOpen = false
                            viewModel.launch(this, packageName)
                        },
                        onDismiss = { drawerOpen = false },
                    )
                }

                if (settingsOpen) {
                    SettingsSheet(
                        settings = settings,
                        iconPacks = iconPacks,
                        onDismiss = { settingsOpen = false },
                        onSave = { updated -> scope.launch { settingsRepository.save(updated) } },
                        onPickWallpaper = {
                            pickWallpaper.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    )
                }
            }
        }
    }
}