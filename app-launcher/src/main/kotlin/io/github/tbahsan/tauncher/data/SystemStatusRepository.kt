package io.github.tbahsan.tauncher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live system status for the home-screen strip: battery + network type.
 *
 * Permission policy (PROJECT.md §9): this is the first Tier-1 feature.
 * ACCESS_NETWORK_STATE is a benign normal permission — no prompt, no special
 * access. Battery needs nothing at all: the system's sticky
 * ACTION_BATTERY_CHANGED broadcast is free and instant.
 *
 * Both sources are event-driven (broadcast receiver + network callback) —
 * no polling timers, launcher-grade battery citizenship. The receiver and
 * callback live for the process lifetime; the launcher process IS the home
 * app, which is exactly how system launchers behave.
 *
 * The status read never throws: a launcher must not die over a battery
 * reading, so every Android-side call is guarded and degrades to Offline/0.
 */
class SystemStatusRepository(private val context: Context) {

    private val _battery = MutableStateFlow(readBatterySticky())
    val battery: StateFlow<BatteryState> = _battery.asStateFlow()

    private val _network = MutableStateFlow(readNetworkKind())
    val network: StateFlow<NetworkKind> = _network.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(recvContext: Context?, intent: Intent) {
            _battery.value = batteryStateFrom(intent)
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { _network.value = readNetworkKind() }
        override fun onLost(network: Network) { _network.value = readNetworkKind() }
        override fun onLosing(network: Network, maxMsToLive: Int) { _network.value = readNetworkKind() }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { _network.value = readNetworkKind() }
    }

    private var networkRegistered = false

    init {
        // Sticky system broadcast: the receiver tracks changes from here on.
        ContextCompat.registerReceiver(
            context,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // Event-driven network updates — no timer, no polling. Guarded:
        // if a device ever revokes the permission, the strip stays Offline.
        networkRegistered = runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching false
            cm.registerDefaultNetworkCallback(networkCallback)
            true
        }.getOrDefault(false)
    }

    /** Release receiver and network callback when the ViewModel clears. */
    fun close() {
        runCatching { context.unregisterReceiver(batteryReceiver) }
        if (networkRegistered) {
            runCatching {
                context.getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(networkCallback)
            }
            networkRegistered = false
        }
    }

    private fun batteryStateFrom(intent: Intent): BatteryState {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return BatteryState(
            percent = BatteryMath.percent(
                intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
            ),
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
        )
    }

    /** Current network kind. Never throws. */
    private fun readNetworkKind(): NetworkKind = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java)
            ?: return@runCatching NetworkKind.Offline
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            ?: return@runCatching NetworkKind.Offline
        NetworkClassifier.classify(
            hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            hasCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
            hasEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
        )
    }.getOrDefault(NetworkKind.Offline)

    /** Instant snapshot: the sticky broadcast answers a null-receiver query. */
    private fun readBatterySticky(): BatteryState {
        val sticky = ContextCompat.registerReceiver(
            context,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        ) ?: return BatteryState(percent = 0, charging = false)
        return batteryStateFrom(sticky)
    }
}
