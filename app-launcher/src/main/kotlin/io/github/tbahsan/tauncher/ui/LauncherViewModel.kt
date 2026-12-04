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
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.SystemStatusRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())

    /** Immutable view for the UI — collected with collectAsStateWithLifecycle. */
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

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
            _apps.value = repository.loadLaunchableApps()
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