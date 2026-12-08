package io.github.tbahsan.tauncher.ui

import android.net.TrafficStats
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.SimSlotStatus
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime

/**
 * Full-width architectural home topbar:
 * - Left: Dual-SIM network signal bars + carrier names (or 1-tap permission prompt if ungranted)
 * - Right: optional time Â· network type Â· optional â†‘â†“ live speed Â· battery glyph Â· percent
 */
@Composable
fun StatusStrip(
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkKind>,
    simSlots: StateFlow<List<SimSlotStatus>>,
    hasPhonePermission: StateFlow<Boolean>,
    showSimStatus: Boolean = true,
    showClock: Boolean = false,
    showNetworkSpeed: Boolean = false,
    clockTimeFormat: ClockTimeFormat = ClockTimeFormat.SYSTEM,
    inkOverride: Color? = null,
    onRequestPhonePermission: () -> Unit = {},
    onOpenControlCenter: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val bat by battery.collectAsStateWithLifecycle()
    val net by network.collectAsStateWithLifecycle()
    val sims by simSlots.collectAsStateWithLifecycle()
    val phonePerm by hasPhonePermission.collectAsStateWithLifecycle()
    val ink = inkOverride ?: MaterialTheme.colorScheme.onSurface
    val timeFormatter = rememberClockFormatter(clockTimeFormat)

    var speedLabel by remember(showNetworkSpeed) { mutableStateOf("") }
    LaunchedEffect(showNetworkSpeed) {
        if (!showNetworkSpeed) {
            speedLabel = ""
            return@LaunchedEffect
        }
        var lastRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        var lastTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        while (true) {
            delay(2000)
            val rx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val tx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            val downKb = ((rx - lastRx).coerceAtLeast(0L) / 2048L)
            val upKb = ((tx - lastTx).coerceAtLeast(0L) / 2048L)
            lastRx = rx
            lastTx = tx
            speedLabel = "â†“${formatRate(downKb)} â†‘${formatRate(upKb)}"
        }
    }

    val netLabel = stringResource(
        when (net) {
            NetworkKind.Wifi -> R.string.network_wifi
            NetworkKind.Mobile -> R.string.network_mobile
            NetworkKind.Ethernet -> R.string.network_ethernet
            NetworkKind.Vpn -> R.string.network_vpn
            NetworkKind.Offline -> R.string.network_offline
        },
    )
    val pctLabel = stringResource(R.string.battery_percent, bat.percent)
    val cd = stringResource(R.string.status_strip_cd, netLabel, pctLabel)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Dual-SIM network bars + SIM carrier names
        if (showSimStatus) {
            if (!phonePerm) {
                Row(
                    modifier = Modifier
                        .clickable(onClick = onRequestPhonePermission)
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignalBarsGlyph(level = 2, ink = ink.copy(alpha = 0.55f))
                    Text(
                        text = stringResource(R.string.status_sim_enable),
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            } else {
                val shown = sims.take(2)
                Row(
                    modifier = Modifier
                        .clickable(onClick = onOpenControlCenter)
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (shown.isEmpty()) {
                        for (i in 0 until 2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("SIM ${i + 1}", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.55f), maxLines = 1)
                                SignalBarsGlyph(level = 0, ink = ink.copy(alpha = 0.45f))
                                Text("—", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.55f), maxLines = 1)
                            }
                            if (i == 0) Text("·", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.35f))
                        }
                    } else {
                        for ((index, sim) in shown.withIndex()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SIM ${sim.slotIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink.copy(alpha = 0.55f),
                                    maxLines = 1,
                                )
                                SignalBarsGlyph(level = sim.signalLevel, ink = ink)
                                Text(
                                    text = sim.carrierName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ink.copy(alpha = 0.94f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 84.dp),
                                )
                            }
                            if (index < shown.lastIndex) {
                                Text("·", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Right: Clock Â· Network Â· Speed Â· Battery
        Row(
            modifier = Modifier.clickable(onClick = onOpenControlCenter),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showClock) {
                Text(
                    text = LocalTime.now().format(timeFormatter),
                    style = MaterialTheme.typography.labelMedium,
                    color = ink,
                )
                Text("Â·", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.5f))
            }
            Text(
                text = netLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ink,
            )
            if (showNetworkSpeed && speedLabel.isNotEmpty()) {
                Text(
                    text = speedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.78f),
                )
            }
            Text("Â·", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.5f))
            BatteryGlyph(percent = bat.percent, ink = ink)
            if (bat.charging) {
                ChargeBolt(ink = ink)
            }
            Text(
                text = pctLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ink,
            )
        }
    }
}

@Composable
private fun SignalBarsGlyph(level: Int, ink: Color) {
    val clamped = level.coerceIn(0, 4)
    Canvas(modifier = Modifier.size(width = 14.dp, height = 10.dp)) {
        val barCount = 4
        val gap = 1.4.dp.toPx()
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val frac = (i + 1) / barCount.toFloat()
            val h = (size.height * (0.30f + 0.70f * frac))
            val x = i * (barWidth + gap)
            val y = size.height - h
            val active = (i + 1) <= clamped
            drawRoundRect(
                color = ink.copy(alpha = if (active) 0.95f else 0.24f),
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

private fun formatRate(kbPerSec: Long): String =
    if (kbPerSec >= 1024L) "${kbPerSec / 1024L}M" else "${kbPerSec}K"

@Composable
private fun BatteryGlyph(percent: Int, ink: Color) {
    Canvas(modifier = Modifier.size(width = 20.dp, height = 11.dp)) {
        val stroke = 1.3.dp.toPx()
        val nubWidth = 2.dp.toPx()
        val bodyWidth = size.width - nubWidth - 1.dp.toPx()
        val bodyHeight = size.height - stroke
        val top = stroke / 2f
        val left = stroke / 2f

        drawRoundRect(
            color = ink,
            topLeft = Offset(left, top),
            size = Size(bodyWidth - stroke, bodyHeight),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = stroke),
        )

        val nubHeight = size.height * 0.45f
        drawRect(
            color = ink,
            topLeft = Offset(bodyWidth + 0.5.dp.toPx(), (size.height - nubHeight) / 2f),
            size = Size(nubWidth, nubHeight),
        )

        val inset = stroke * 1.6f
        val maxFill = (bodyWidth - stroke - inset * 2).coerceAtLeast(0f)
        val fillWidth = maxFill * (percent.coerceIn(0, 100) / 100f)
        val fillTop = top + inset
        val fillLeft = left + inset
        val bodyBottom = top + bodyHeight
        if (fillWidth > 0.5f) {
            drawRoundRect(
                color = ink,
                topLeft = Offset(fillLeft, fillTop),
                size = Size(fillWidth, (bodyBottom - inset - fillTop).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

@Composable
private fun ChargeBolt(ink: Color) {
    Canvas(modifier = Modifier.size(width = 7.dp, height = 11.dp)) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.62f, 0f)
            lineTo(w * 0.10f, h * 0.58f)
            lineTo(w * 0.46f, h * 0.58f)
            lineTo(w * 0.38f, h)
            lineTo(w * 0.90f, h * 0.40f)
            lineTo(w * 0.54f, h * 0.40f)
            close()
        }
        drawPath(bolt, color = ink)
    }
}
