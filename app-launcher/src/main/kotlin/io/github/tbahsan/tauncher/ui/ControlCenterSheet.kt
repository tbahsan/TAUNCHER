package io.github.tbahsan.tauncher.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.DrawerMotionEffect
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.ThemeMode
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime
import kotlin.math.roundToInt

/**
 * Premium Monochrome Bento Control Center:
 * - Floating frosted Bento glass card with swipe-up-to-dismiss & spring entrance
 * - Left 2Ã—2 Connectivity & Quick Actions Bento (Wi-Fi, Bluetooth, Torch, Lock)
 * - Right twin tall Vertical Capsule Sliders (Brightness + Media Volume)
 * - Sleek single-row Launcher Mode pills (Theme, Girih, All Apps, Display)
 */
@Composable
fun ControlCenterOverlay(
    settings: LauncherSettings,
    battery: StateFlow<BatteryState>,
    onDismiss: () -> Unit,
    onSaveSettings: (LauncherSettings) -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenAdvancedSettings: () -> Unit,
    onLockScreen: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val cs = MaterialTheme.colorScheme
    val bat by battery.collectAsStateWithLifecycle()
    val timeFormatter = rememberClockFormatter(settings.clockTimeFormat)

    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val maxVol = remember(audio) { audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15 }
    var volume by remember(audio) {
        mutableFloatStateOf(
            (audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).toFloat() / maxVol.toFloat(),
        )
    }

    var brightness by remember(activity) {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0f..1f) current else 0.55f)
    }
    var brightnessAuto by remember(activity) {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableStateOf(current < 0f)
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

    fun tick() {
        if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val surfaceAlpha = if (settings.frostedGlass) DesignTokens.StudioSurfaceAlpha else 0.97f
    val scrimAlpha = if (settings.frostedGlass) 0.34f else 0.46f
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val ccAnimMs = MotionTokens.durationMs(MotionTokens.CONTROL_CENTER_MS, settings.motionScale, reduceMotion)
    var entered by remember { mutableStateOf(settings.controlCenterEffect == DrawerMotionEffect.NONE || ccAnimMs == 0) }
    LaunchedEffect(Unit) { entered = true }
    val enterFrac by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (settings.controlCenterEffect == DrawerMotionEffect.NONE || ccAnimMs == 0) {
            tween(0)
        } else {
            spring(dampingRatio = 0.84f, stiffness = 420f)
        },
        label = "ccEnter",
    )

    val dismissSwipePx = with(density) { 46.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.scrim.copy(alpha = scrimAlpha * enterFrac))
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dy += dragAmount
                        if (dy < -dismissSwipePx) {
                            onDismiss()
                        }
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = cs.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    alpha = enterFrac.coerceIn(0f, 1f)
                    if (settings.controlCenterEffect == DrawerMotionEffect.SLIDE) {
                        translationY = (1f - enterFrac) * -280f
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quiet premium header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = LocalTime.now().format(timeFormatter),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.battery_percent, bat.percent),
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.clip(CircleShape).clickable {
                                tick()
                                onDismiss()
                                onOpenCustomize()
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                TauncherIcon(TauncherGlyph.CUSTOMIZE, tint = cs.onSurface, size = 15.dp)
                                Text(stringResource(R.string.cc_live_studio), style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            }
                        }
                        BentoHeaderIconButton(
                            glyph = TauncherGlyph.SETTINGS,
                            onClick = {
                                tick()
                                onDismiss()
                                onOpenAdvancedSettings()
                            },
                        )
                    }
                }

                // Quick actions (clean row)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BentoActionCircle(
                        glyph = TauncherGlyph.WIFI,
                        label = stringResource(R.string.cc_panel_internet),
                        active = false,
                        onClick = {
                            tick()
                            launchSystemPanel(context, Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS)
                        },
                    )
                    BentoActionCircle(
                        glyph = TauncherGlyph.BLUETOOTH,
                        label = stringResource(R.string.cc_panel_bluetooth),
                        active = false,
                        onClick = {
                            tick()
                            launchSystemPanel(context, Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS)
                        },
                    )
                    if (flashCameraId != null) {
                        BentoActionCircle(
                            glyph = TauncherGlyph.TORCH,
                            label = stringResource(R.string.cc_torch),
                            active = torchOn,
                            onClick = {
                                tick()
                                val enable = !torchOn
                                val ok = runCatching {
                                    cameraManager?.setTorchMode(flashCameraId, enable)
                                    true
                                }.getOrDefault(false)
                                if (ok) torchOn = enable
                            },
                        )
                    } else {
                        BentoActionCircle(
                            glyph = TauncherGlyph.DISPLAY,
                            label = stringResource(R.string.cc_panel_display),
                            active = false,
                            onClick = {
                                tick()
                                launchSystemPanel(context, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
                            },
                        )
                    }
                    BentoActionCircle(
                        glyph = TauncherGlyph.LOCK,
                        label = stringResource(R.string.cc_lock_short),
                        active = false,
                        onClick = {
                            tick()
                            onDismiss()
                            onLockScreen()
                        },
                    )
                }

                // Slim sliders
                SlimSliderRow(
                    glyph = TauncherGlyph.BRIGHTNESS,
                    label = if (brightnessAuto) stringResource(R.string.cc_brightness_auto) else "${(brightness * 100).roundToInt()}%",
                    value = brightness,
                    onValueChange = { level ->
                        brightnessAuto = false
                        brightness = level.coerceIn(0.05f, 1.0f)
                        activity?.window?.let { win ->
                            val params = win.attributes
                            params.screenBrightness = brightness
                            win.attributes = params
                        }
                    },
                    onIconClick = {
                        tick()
                        brightnessAuto = true
                        brightness = 0.55f
                        activity?.window?.let { win ->
                            val params = win.attributes
                            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            win.attributes = params
                        }
                    },
                )
                SlimSliderRow(
                    glyph = TauncherGlyph.VOLUME,
                    label = "${(volume * 100).roundToInt()}%",
                    value = volume,
                    onValueChange = { fraction ->
                        volume = fraction.coerceIn(0f, 1f)
                        audio?.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (volume * maxVol).roundToInt().coerceIn(0, maxVol),
                            0,
                        )
                    },
                    onIconClick = {
                        tick()
                        launchSystemPanel(context, Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS)
                    },
                )

                // Minimal launcher toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val nextTheme = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> ThemeMode.DARK
                        ThemeMode.DARK -> ThemeMode.LIGHT
                        ThemeMode.LIGHT -> ThemeMode.SYSTEM
                    }
                    BentoCompactPill(
                        glyph = TauncherGlyph.THEME,
                        label = settings.themeMode.label,
                        active = settings.themeMode != ThemeMode.SYSTEM,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onSaveSettings(settings.copy(themeMode = nextTheme))
                        },
                    )
                    BentoCompactPill(
                        glyph = TauncherGlyph.GIRIH,
                        label = stringResource(R.string.cc_girih_short),
                        active = settings.geometryEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onSaveSettings(settings.copy(geometryEnabled = !settings.geometryEnabled))
                        },
                    )
                    BentoCompactPill(
                        glyph = TauncherGlyph.ALL_APPS,
                        label = stringResource(R.string.cc_all_apps_short),
                        active = settings.showAllAppsButton,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onSaveSettings(settings.copy(showAllAppsButton = !settings.showAllAppsButton))
                        },
                    )
                }

                // Tactile dismiss handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(cs.onSurfaceVariant.copy(alpha = 0.45f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoHeaderIconButton(
    glyph: TauncherGlyph,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            TauncherIcon(glyph = glyph, tint = cs.onSurface, size = 16.dp)
        }
    }
}

@Composable
private fun BentoActionCircle(
    glyph: TauncherGlyph,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val circleBg = if (active) cs.primary else cs.surfaceContainerHigh
    val iconTint = if (active) cs.onPrimary else cs.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = circleBg,
            border = BorderStroke(1.dp, if (active) cs.primary.copy(alpha = 0.6f) else cs.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                TauncherIcon(glyph = glyph, tint = iconTint, size = 20.dp)
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SlimSliderRow(
    glyph: TauncherGlyph,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onIconClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var widthPx by remember { mutableFloatStateOf(1f) }
    val clamped = value.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    onValueChange((down.position.x / widthPx).coerceIn(0f, 1f))
                    drag(down.id) { change ->
                        change.consume()
                        onValueChange((change.position.x / widthPx).coerceIn(0f, 1f))
                    }
                }
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .background(cs.primary.copy(alpha = 0.18f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onIconClick),
                    contentAlignment = Alignment.Center,
                ) {
                    TauncherIcon(glyph = glyph, tint = cs.onSurface, size = 17.dp)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurface,
                )
            }
        }
    }
}

@Composable
private fun BentoCompactPill(
    glyph: TauncherGlyph,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val bg = if (active) cs.primary else cs.surfaceContainerHigh
    val fg = if (active) cs.onPrimary else cs.onSurface

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, if (active) cs.primary.copy(alpha = 0.6f) else cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TauncherIcon(glyph = glyph, tint = fg, size = 16.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun launchSystemPanel(context: Context, action: String, fallbackAction: String) {
    val started = runCatching {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
    if (!started) {
        runCatching {
            context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.getOrNull()
    }
}
