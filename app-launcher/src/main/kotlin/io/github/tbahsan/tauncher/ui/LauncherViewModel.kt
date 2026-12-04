package io.github.tbahsan.tauncher.ui

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppRepository
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.IconPackRepository
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.SettingsRepository
import io.github.tbahsan.tauncher.data.SystemStatusRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds what the home screen shows. Survives configuration changes (rotation etc).
 *
 * The app list used to load synchronously in the constructor — on the main
 * thread — which freezes the first frame on devices with many apps. It now
 * loads on Dispatchers.IO and publishes through a StateFlow: the UI starts
 * immediately with an empty list and recomposes the moment apps arrive.
 * (PROJECT.md Phase 1 · §12 G6 discipline.)
 */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val iconPackRepository = IconPackRepository(application)

    /** Raw app list carrying ORIGINAL icons; pack resolution layers on top. */
    private val _rawApps = MutableStateFlow<List<AppInfo>>(emptyList())

    private val _iconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())

    /** Installed icon packs, for the settings sheet's Icon pack row. */
    val iconPacks: StateFlow<List<InstalledIconPack>> = _iconPacks.asStateFlow()

    /**
     * The UI's app list: raw apps with the selected pack's icons substituted
     * wherever mappings exist — Original stays the permanent fallback.
     * Reactive on both inputs: changing the pack re-resolves instantly.
     * Resolution runs on IO (flowOn) and drawables are cached, so switching
     * packs restyles home + drawer smoothly instead of on the main thread.
     */
    val apps: StateFlow<List<AppInfo>> = settingsRepository.settings
        .flatMapLatest { s ->
            _rawApps.map { raw -> iconPackRepository.applyTo(raw, s.iconPackPackage) }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val statusRepository = SystemStatusRepository(application)

    /**
     * Live battery + network type for the home status strip — the
     * LineageOS-gap differentiators (PROJECT.md §9). Event-driven sources,
     * exposed as StateFlows like everything else in the UI layer.
     */
    val battery: StateFlow<BatteryState> = statusRepository.battery
    val network: StateFlow<NetworkKind> = statusRepository.network

    init {
        // viewModelScope is tied to the ViewModel's lifecycle: the job is
        // cancelled automatically if the ViewModel dies mid-load.
        viewModelScope.launch(Dispatchers.IO) {
            _rawApps.value = repository.loadLaunchableApps()
            _iconPacks.value = iconPackRepository.installedPacks()
        }
    }

    /** Starts another app's main activity — exactly what a launcher does for every icon tap. */
    fun launch(context: Context, packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            // Hardened: a vanished or disabled app must never crash the launcher.
            Toast.makeText(context, context.getString(R.string.cant_open_app), Toast.LENGTH_SHORT).show()
            return
        }
        context.startActivity(intent)
    }
}