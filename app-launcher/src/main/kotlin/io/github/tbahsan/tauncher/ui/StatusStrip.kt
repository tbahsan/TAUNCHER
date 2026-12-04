package io.github.tbahsan.tauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.NetworkKind
import kotlinx.coroutines.flow.StateFlow

/**
 * The slim status strip at the top of the home screen:
 * network type · battery glyph · charge bolt · percent.
 *
 * These are the LineageOS-gap differentiators (PROJECT.md §9): battery
 * percent and network type — both Tier 0/1, no special permissions. The
 * chrome is never tinted from the wallpaper: ink only, following system
 * dark/light mode like every other surface of the launcher.
 *
 * Everything is drawn with Canvas — no bitmap assets, keeping builds
 * reproducible and the APK lean, in the spirit of the girih layer.
 */
@Composable
fun StatusStrip(
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkKind>,
    modifier: Modifier = Modifier,
) {
    val state by battery.collectAsStateWithLifecycle()
    val kind by network.collectAsStateWithLifecycle()
    val ink = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(kind.labelRes()),
            style = MaterialTheme.typography.labelSmall,
            color = ink,
        )
        BatteryGlyph(percent = state.percent, ink = ink)
        if (state.charging) {
            ChargeBolt(ink = ink)
        }
        Text(
            text = stringResource(R.string.battery_percent, state.percent),
            style = MaterialTheme.typography.labelSmall,
            color = ink,
        )
    }
}

private fun NetworkKind.labelRes(): Int = when (this) {
    NetworkKind.Wifi -> R.string.network_wifi
    NetworkKind.Mobile -> R.string.network_mobile
    NetworkKind.Ethernet -> R.string.network_ethernet
    NetworkKind.Vpn -> R.string.network_vpn
    NetworkKind.Offline -> NetworkKind.Offline.let { R.string.network_offline }
}

/** Battery outline + proportional fill + terminal nub. Pure Canvas. */
@Composable
private fun BatteryGlyph(percent: Int, ink: Color) {
    Canvas(modifier = Modifier.size(width = 20.dp, height = 10.dp)) {
        val stroke = 1.2.dp.toPx()
        val capWidth = 1.6.dp.toPx()
        val bodyLeft = stroke / 2
        val bodyTop = stroke / 2
        val bodyRight = size.width - capWidth - stroke
        val bodyBottom = size.height - stroke / 2

        // Body outline.
        drawRoundRect(
            color = ink,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyRight - bodyLeft, bodyBottom - bodyTop),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = stroke),
        )
        // Positive terminal nub, fused to the body edge.
        drawRoundRect(
            color = ink,
            topLeft = Offset(size.width - capWidth - stroke / 2, size.height * 0.32f),
            size = Size(capWidth, size.height * 0.36f),
            cornerRadius = CornerRadius(capWidth / 2, capWidth / 2),
        )
        // Proportional fill, inset inside the outline.
        val inset = stroke * 1.6f
        val fillLeft = bodyLeft + inset
        val fillTop = bodyTop + inset
        val fillWidth = (bodyRight - inset - fillLeft) * (percent.coerceIn(0, 100) / 100f)
        if (fillWidth > 0.5f) {
            drawRoundRect(
                color = ink,
                topLeft = Offset(fillLeft, fillTop),
                size = Size(fillWidth, bodyBottom - inset - fillTop),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

/** Small bolt shown while charging. Vector-only, like all Tauncher artwork. */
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
