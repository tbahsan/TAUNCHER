package io.github.tbahsan.tauncher.data

/**
 * Which kind of network is currently carrying traffic.
 *
 * Deliberately coarse: API 37's NetworkCapabilities exposes no radio-subtype
 * constants, so LTE/5G cannot be identified without the dangerous
 * READ_PHONE_STATE permission — which §9 forbids. The strip shows what we
 * can honestly see (Wi-Fi / Mobile / Ethernet / VPN / Offline) and never
 * fakes radio-level detail. Signal bars stay rejected (decision 2026-12-04).
 */
enum class NetworkKind { Wifi, Mobile, Ethernet, Vpn, Offline }

/** Battery snapshot from the system's sticky broadcast. */
data class BatteryState(val percent: Int, val charging: Boolean)

/** Live SIM slot summary for the dual-SIM home topbar. */
data class SimSlotStatus(
    val slotIndex: Int,
    val subscriptionId: Int,
    val carrierName: String,
    /** Signal level 0..4 from Android SignalStrength.getLevel(). */
    val signalLevel: Int,
)

/** Pure SIM status formatting & clamping helpers — JVM golden-testable. */
object SimStatusHelper {
    fun clampSignalLevel(level: Int): Int = level.coerceIn(0, 4)

    fun resolveCarrierName(
        displayName: CharSequence?,
        carrierName: CharSequence?,
        networkOperatorName: String?,
        slotIndex: Int,
    ): String {
        val raw = listOf(displayName, carrierName, networkOperatorName)
            .firstOrNull { !it.isNullOrBlank() }
            ?.toString()
            ?.trim()
            .orEmpty()
        return raw.ifEmpty { "SIM ${slotIndex + 1}" }
    }
}

/**
 * Pure classification — no Android types in sight, so the JVM golden tests
 * verify it without a device (PROJECT.md §12 G6 discipline). The repository
 * translates NetworkCapabilities into booleans and delegates the decision here.
 *
 * Precedence: Wi-Fi > cellular > ethernet > VPN. A VPN usually rides on one
 * of the others (its capabilities then include the underlying transport,
 * which wins); "VPN" only shows when it is genuinely the only view we have.
 */
object NetworkClassifier {
    fun classify(
        hasWifi: Boolean,
        hasCellular: Boolean,
        hasEthernet: Boolean,
        hasVpn: Boolean,
    ): NetworkKind = when {
        hasWifi -> NetworkKind.Wifi
        hasCellular -> NetworkKind.Mobile
        hasEthernet -> NetworkKind.Ethernet
        hasVpn -> NetworkKind.Vpn
        else -> NetworkKind.Offline
    }
}

/** Pure battery math — golden-testable, defensive against missing extras. */
object BatteryMath {
    /** level/scale → percent, clamped. Garbage inputs (-1 extras, scale 0) → 0. */
    fun percent(level: Int, scale: Int): Int {
        if (level < 0 || scale <= 0) return 0
        return ((level.toLong() * 100) / scale).toInt().coerceIn(0, 100)
    }
}
