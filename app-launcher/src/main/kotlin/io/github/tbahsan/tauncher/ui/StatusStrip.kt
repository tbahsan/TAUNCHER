package io.github.tbahsan.tauncher.ui

import android.net.TrafficStats
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime

/**
 * Slim top-right home status strip: optional time · network type · optional ↑↓ live speed ·
 * battery glyph · percent (PROJECT.md §9 — Tier 0/1 only).
 */
@Composable
fun StatusStrip(
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkKind>,
    showClock: Boolean = false,
    showNetworkSpeed: Boolean = false,
    clockTimeFormat: ClockTimeFormat = ClockTimeFormat.SYSTEM,
    inkOverride: Color? = null,
    modifier: Modifier = Modifier,
) {
    val bat by battery.collectAsStateWithLifecycle()
    val net by network.collectAsStateWithLifecycle()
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
            speedLabel = "↓${formatRate(downKb)} ↑${formatRate(upKb)}"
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
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showClock) {
            Text(
                text = LocalTime.now().format(timeFormatter),
                style = MaterialTheme.typography.labelMedium,
                color = ink,
            )
            Text("·", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.5f))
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
        Text("·", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.5f))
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
