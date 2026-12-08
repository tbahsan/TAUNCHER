package io.github.tbahsan.tauncher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.telephony.SignalStrength
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live system status for the home-screen topbar: battery, network type, and dual-SIM signal + names.
 *
 * Battery & network are event-driven (sticky broadcast + network callback).
 * Dual-SIM signal & carrier names use SubscriptionManager + per-subscription TelephonyCallback
 * when READ_PHONE_STATE is granted, degrading gracefully if revoked or absent.
 */
class SystemStatusRepository(private val context: Context) {

    private val _battery = MutableStateFlow(readBatterySticky())
    val battery: StateFlow<BatteryState> = _battery.asStateFlow()

    private val _network = MutableStateFlow(readNetworkKind())
    val network: StateFlow<NetworkKind> = _network.asStateFlow()

    private val _hasPhonePermission = MutableStateFlow(hasPhonePerm())
    val hasPhonePermission: StateFlow<Boolean> = _hasPhonePermission.asStateFlow()

    private val _simSlots = MutableStateFlow<List<SimSlotStatus>>(emptyList())
    val simSlots: StateFlow<List<SimSlotStatus>> = _simSlots.asStateFlow()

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
    private val subCallbacks = mutableListOf<Pair<TelephonyManager, TelephonyCallback>>()
    private var subscriptionsListener: SubscriptionManager.OnSubscriptionsChangedListener? = null

    init {
        ContextCompat.registerReceiver(
            context,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        networkRegistered = runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching false
            cm.registerDefaultNetworkCallback(networkCallback)
            true
        }.getOrDefault(false)

        registerSubscriptionsListener()
        refreshSimStatus()
    }

    fun refreshSimStatus() {
        val granted = hasPhonePerm()
        _hasPhonePermission.value = granted
        clearTelephonyCallbacks()
        if (!granted) {
            _simSlots.value = emptyList()
            return
        }
        syncSimSubscriptions()
    }

    @SuppressLint("MissingPermission")
    private fun registerSubscriptionsListener() {
        val sm = context.getSystemService(SubscriptionManager::class.java) ?: return
        val listener = object : SubscriptionManager.OnSubscriptionsChangedListener() {
            override fun onSubscriptionsChanged() {
                if (hasPhonePerm()) {
                    syncSimSubscriptions()
                }
            }
        }
        runCatching {
            sm.addOnSubscriptionsChangedListener(context.mainExecutor, listener)
            subscriptionsListener = listener
        }
    }

    @SuppressLint("MissingPermission")
    private fun syncSimSubscriptions() {
        val sm = context.getSystemService(SubscriptionManager::class.java)
        val baseTm = context.getSystemService(TelephonyManager::class.java)
        if (sm == null || baseTm == null) {
            _simSlots.value = emptyList()
            return
        }

        val subs = runCatching { sm.activeSubscriptionInfoList }.getOrNull()
            .orEmpty()
            .sortedBy { it.simSlotIndex }
            .take(2)

        if (subs.isEmpty()) {
            _simSlots.value = emptyList()
            return
        }

        val initial = subs.map { info ->
            val subTm = runCatching { baseTm.createForSubscriptionId(info.subscriptionId) }.getOrNull()
            val level = SimStatusHelper.clampSignalLevel(
                runCatching { subTm?.signalStrength?.level ?: 0 }.getOrDefault(0),
            )
            val name = SimStatusHelper.resolveCarrierName(
                displayName = info.displayName,
                carrierName = info.carrierName,
                networkOperatorName = runCatching { subTm?.networkOperatorName }.getOrNull(),
                slotIndex = info.simSlotIndex,
            )
            if (subTm != null) {
                val cb = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                        val updatedLevel = SimStatusHelper.clampSignalLevel(signalStrength.level)
                        _simSlots.value = _simSlots.value.map { slot ->
                            if (slot.subscriptionId == info.subscriptionId) slot.copy(signalLevel = updatedLevel) else slot
                        }
                    }
                }
                val ok = runCatching {
                    subTm.registerTelephonyCallback(context.mainExecutor, cb)
                    true
                }.getOrDefault(false)
                if (ok) {
                    subCallbacks += subTm to cb
                }
            }
            SimSlotStatus(
                slotIndex = info.simSlotIndex,
                subscriptionId = info.subscriptionId,
                carrierName = name,
                signalLevel = level,
            )
        }
        _simSlots.value = initial
    }

    private fun clearTelephonyCallbacks() {
        for ((tm, cb) in subCallbacks) {
            runCatching { tm.unregisterTelephonyCallback(cb) }
        }
        subCallbacks.clear()
    }

    private fun hasPhonePerm(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    /** Release receivers and callbacks when the ViewModel clears. */
    fun close() {
        runCatching { context.unregisterReceiver(batteryReceiver) }
        if (networkRegistered) {
            runCatching {
                context.getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(networkCallback)
            }
            networkRegistered = false
        }
        clearTelephonyCallbacks()
        subscriptionsListener?.let { listener ->
            runCatching {
                context.getSystemService(SubscriptionManager::class.java)
                    ?.removeOnSubscriptionsChangedListener(listener)
            }
            subscriptionsListener = null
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
