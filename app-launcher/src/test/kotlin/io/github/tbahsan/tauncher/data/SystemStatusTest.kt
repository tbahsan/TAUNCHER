package io.github.tbahsan.tauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Golden tests for the pure status logic (PROJECT.md §12 G6 discipline):
 * no Android classes involved, runs on the JVM in CI next to the calendar
 * vectors. The Android-side glue (broadcast receiver, network callback) is
 * verified on a real device; everything decidable is decided here.
 */
class SystemStatusTest {

    // --- Network classification: precedence Wi-Fi > Mobile > Ethernet > VPN ---

    @Test
    fun wifiOutranksCellular() {
        assertEquals(NetworkKind.Wifi, NetworkClassifier.classify(true, true, false, false))
    }

    @Test
    fun cellularWhenNoWifi() {
        assertEquals(NetworkKind.Mobile, NetworkClassifier.classify(false, true, false, false))
    }

    @Test
    fun ethernetBeatsVpnOnly() {
        assertEquals(NetworkKind.Ethernet, NetworkClassifier.classify(false, false, true, true))
    }

    @Test
    fun vpnWhenOnlyVpn() {
        assertEquals(NetworkKind.Vpn, NetworkClassifier.classify(false, false, false, true))
    }

    @Test
    fun offlineWhenNothing() {
        assertEquals(NetworkKind.Offline, NetworkClassifier.classify(false, false, false, false))
    }

    // --- Battery percent math: defensive against garbage from the system ---

    @Test
    fun percentNormal() {
        assertEquals(72, BatteryMath.percent(72, 100))
    }

    @Test
    fun percentClampsMissingExtras() {
        assertEquals(0, BatteryMath.percent(-1, 100)) // EXTRA_LEVEL absent
        assertEquals(0, BatteryMath.percent(50, 0))   // division-by-zero guard
        assertEquals(0, BatteryMath.percent(50, -1))  // negative scale guard
    }

    @Test
    fun percentHandlesFractionalScale() {
        assertEquals(33, BatteryMath.percent(1, 3))
    }

    @Test
    fun percentNeverExceeds100() {
        assertEquals(100, BatteryMath.percent(120, 100))
    }

    // --- Dual-SIM helper golden tests ---

    @Test
    fun simSignalClampsToZeroThroughFour() {
        assertEquals(0, SimStatusHelper.clampSignalLevel(-2))
        assertEquals(2, SimStatusHelper.clampSignalLevel(2))
        assertEquals(4, SimStatusHelper.clampSignalLevel(9))
    }

    @Test
    fun simCarrierNameResolvesWithCleanFallbacks() {
        assertEquals("Grameenphone", SimStatusHelper.resolveCarrierName(" Grameenphone ", "GP", "47001", 0))
        assertEquals("Robi", SimStatusHelper.resolveCarrierName(null, "Robi", "47002", 1))
        assertEquals("SIM 2", SimStatusHelper.resolveCarrierName("", "  ", null, 1))
    }
}
