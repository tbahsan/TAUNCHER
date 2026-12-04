package io.github.tbahsan.tauncher.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import kotlin.math.roundToInt

/**
 * In-launcher Control Center (PROJECT.md §9 — Tier 0, zero permissions).
 *
 * Volume slider (AudioManager), launcher window brightness slider, torch
 * toggle (CameraManager.setTorchMode needs no camera permission since API 23),
 * and one-tap shortcuts to system panels (Wi-Fi/Internet, Bluetooth, Display,
 * Sound) because Android reserves radio toggles for SystemUI.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ControlCenterSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val maxVol = remember(audio) { audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15 }
    var volume by remember(audio) {
        mutableFloatStateOf(
            (audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).toFloat() / maxVol.toFloat(),
        )
    }

    var brightness by remember(activity) {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0f..1f) current else 0.5f)
    }

    val cameraManager = remember(context) { context.getSystemService(CameraManager::class.java) }
    val flashCameraId = remember(cameraManager) {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    var torchOn by remember { mutableStateOf(false) }
    DisposableEffect(cameraManager, flashCameraId) {
        if (cameraManager == null || flashCameraId == null) {
            onDispose {}
        } else {
            val cb = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == flashCameraId) torchOn = enabled
                }
            }
            runCatching { cameraManager.registerTorchCallback(cb, null) }
            onDispose { runCatching { cameraManager.unregisterTorchCallback(cb) } }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(R.string.control_center_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            // Media volume slider (Tier 0 — AudioManager).
            Column {
                Text(
                    text = stringResource(R.string.cc_volume, (volume * 100).roundToInt()),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = volume,
                    onValueChange = { fraction ->
                        volume = fraction
                        audio?.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (fraction * maxVol).roundToInt().coerceIn(0, maxVol),
                            0,
                        )
                    },
                )
            }

            // Window brightness slider (Tier 0 — no WRITE_SETTINGS needed).
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.cc_brightness, (brightness * 100).roundToInt()),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        brightness = 0.5f
                        activity?.window?.let { win ->
                            val params = win.attributes
                            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            win.attributes = params
                        }
                    }) {
                        Text(stringResource(R.string.cc_brightness_auto))
                    }
                }
                Slider(
                    value = brightness,
                    onValueChange = { level ->
                        brightness = level.coerceIn(0.05f, 1.0f)
                        activity?.window?.let { win ->
                            val params = win.attributes
                            params.screenBrightness = brightness
                            win.attributes = params
                        }
                    },
                )
            }

            // Torch toggle (Tier 0 — CameraManager.setTorchMode).
            if (flashCameraId != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.cc_torch),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = torchOn,
                        onCheckedChange = { enable ->
                            val ok = runCatching {
                                cameraManager?.setTorchMode(flashCameraId, enable)
                                true
                            }.getOrDefault(false)
                            if (ok) torchOn = enable
                        },
                    )
                }
            }

            // Honest handoffs to Android system panels (§9).
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.cc_system_panels),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PanelChip(context, stringResource(R.string.cc_panel_internet), Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS)
                    PanelChip(context, stringResource(R.string.cc_panel_bluetooth), Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS)
                    PanelChip(context, stringResource(R.string.cc_panel_display), Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
                    PanelChip(context, stringResource(R.string.cc_panel_sound), Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS)
                }
            }
        }
    }
}

@Composable
private fun PanelChip(context: Context, label: String, action: String, fallbackAction: String) {
    FilterChip(
        selected = false,
        onClick = {
            val started = runCatching {
                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
            if (!started) {
                runCatching {
                    context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.getOrNull()
            }
        },
        label = { Text(label) },
    )
}
