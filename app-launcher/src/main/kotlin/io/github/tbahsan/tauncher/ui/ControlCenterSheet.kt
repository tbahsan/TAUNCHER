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
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.DrawerMotionEffect
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.ThemeMode
import kotlin.math.roundToInt

/**
 * Bespoke Monochrome Geometry Quick Hub (v0.4.0):
 * Frosted glass overlay with architectural quick tiles (Theme, Girih, All-Apps pill,
 * Torch, Lock Screen, Customize Studio), tactile pill bars for Brightness & Volume,
 * and icon-first system panel shortcuts.
 */
@Composable
fun ControlCenterOverlay(
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onSaveSettings: (LauncherSettings) -> Unit,
    onOpenCustomize: () -> Unit,
    onLockScreen: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptics = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme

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

    fun tick() {
        if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val surfaceAlpha = if (settings.frostedGlass) DesignTokens.FrostedSurfaceAlpha else 0.96f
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
        animationSpec = tween(durationMillis = if (settings.controlCenterEffect == DrawerMotionEffect.NONE) 0 else ccAnimMs),
        label = "ccEnter",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background.copy(alpha = 0.42f * enterFrac))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            color = cs.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    alpha = enterFrac
                    if (settings.controlCenterEffect == DrawerMotionEffect.SLIDE) {
                        translationY = (1f - enterFrac) * -320f
                    }
                }
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.control_center_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.cc_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.clickable(onClick = onDismiss),
                    ) {
                        Box(modifier = Modifier.padding(10.dp)) {
                            TauncherIcon(TauncherGlyph.CLOSE, tint = cs.onSurface, size = 16.dp)
                        }
                    }
                }

                // 2x3 Architectural Quick Hub Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val nextTheme = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> ThemeMode.DARK
                        ThemeMode.DARK -> ThemeMode.LIGHT
                        ThemeMode.LIGHT -> ThemeMode.SYSTEM
                    }
                    QuickHubTile(
                        glyph = TauncherGlyph.THEME,
                        title = stringResource(R.string.settings_theme),
                        subtitle = settings.themeMode.label,
                        active = settings.themeMode != ThemeMode.SYSTEM,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onSaveSettings(settings.copy(themeMode = nextTheme))
                        },
                    )
                    QuickHubTile(
                        glyph = TauncherGlyph.GIRIH,
                        title = stringResource(R.string.cc_tile_girih),
                        subtitle = if (settings.geometryEnabled) settings.girihPattern.label else stringResource(R.string.cc_off),
                        active = settings.geometryEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onSaveSettings(settings.copy(geometryEnabled = !settings.geometryEnabled))
                        },
                    )
                    QuickHubTile(
                        glyph = TauncherGlyph.ALL_APPS,
                        title = stringResource(R.string.cc_tile_all_apps),
                        subtitle = if (settings.showAllAppsButton) stringResource(R.string.cc_shown) else stringResource(R.string.cc_hidden),
                        active = settings.showAllAppsButton,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onSaveSettings(settings.copy(showAllAppsButton = !settings.showAllAppsButton))
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (flashCameraId != null) {
                        QuickHubTile(
                            glyph = TauncherGlyph.TORCH,
                            title = stringResource(R.string.cc_torch),
                            subtitle = if (torchOn) stringResource(R.string.cc_on) else stringResource(R.string.cc_off),
                            active = torchOn,
                            modifier = Modifier.weight(1f),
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
                    }
                    QuickHubTile(
                        glyph = TauncherGlyph.LOCK,
                        title = stringResource(R.string.double_tap_lock),
                        subtitle = stringResource(R.string.cc_tap_lock),
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onDismiss()
                            onLockScreen()
                        },
                    )
                    QuickHubTile(
                        glyph = TauncherGlyph.CUSTOMIZE,
                        title = stringResource(R.string.cc_tile_customize),
                        subtitle = stringResource(R.string.cc_live_studio),
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            tick()
                            onDismiss()
                            onOpenCustomize()
                        },
                    )
                }

                // Architectural pill sliders: Brightness + Volume
                PillLevelBar(
                    glyph = TauncherGlyph.BRIGHTNESS,
                    label = stringResource(R.string.cc_brightness, (brightness * 100).roundToInt()),
                    value = brightness,
                    trailingActionLabel = stringResource(R.string.cc_brightness_auto),
                    onTrailingAction = {
                        tick()
                        brightness = 0.5f
                        activity?.window?.let { win ->
                            val params = win.attributes
                            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            win.attributes = params
                        }
                    },
                    onValueChange = { level ->
                        brightness = level.coerceIn(0.05f, 1.0f)
                        activity?.window?.let { win ->
                            val params = win.attributes
                            params.screenBrightness = brightness
                            win.attributes = params
                        }
                    },
                )

                PillLevelBar(
                    glyph = TauncherGlyph.VOLUME,
                    label = stringResource(R.string.cc_volume, (volume * 100).roundToInt()),
                    value = volume,
                    trailingActionLabel = null,
                    onTrailingAction = null,
                    onValueChange = { fraction ->
                        volume = fraction.coerceIn(0f, 1f)
                        audio?.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (volume * maxVol).roundToInt().coerceIn(0, maxVol),
                            0,
                        )
                    },
                )

                // System panel handoffs (icon-first architectural row)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.cc_system_panels),
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SystemPanelButton(
                            glyph = TauncherGlyph.WIFI,
                            label = stringResource(R.string.cc_panel_internet),
                            modifier = Modifier.weight(1f),
                            onClick = { launchSystemPanel(context, Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS) },
                        )
                        SystemPanelButton(
                            glyph = TauncherGlyph.BLUETOOTH,
                            label = stringResource(R.string.cc_panel_bluetooth),
                            modifier = Modifier.weight(1f),
                            onClick = { launchSystemPanel(context, Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS) },
                        )
                        SystemPanelButton(
                            glyph = TauncherGlyph.DISPLAY,
                            label = stringResource(R.string.cc_panel_display),
                            modifier = Modifier.weight(1f),
                            onClick = { launchSystemPanel(context, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS) },
                        )
                        SystemPanelButton(
                            glyph = TauncherGlyph.SOUND,
                            label = stringResource(R.string.cc_panel_sound),
                            modifier = Modifier.weight(1f),
                            onClick = { launchSystemPanel(context, Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickHubTile(
    glyph: TauncherGlyph,
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val bg = if (active) cs.onSurface else cs.surfaceVariant.copy(alpha = 0.65f)
    val fg = if (active) cs.surface else cs.onSurface
    val subFg = if (active) cs.surface.copy(alpha = 0.72f) else cs.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, cs.outline.copy(alpha = if (active) 0f else DesignTokens.HairlineAlpha)),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TauncherIcon(glyph = glyph, tint = fg, size = 18.dp)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PillLevelBar(
    glyph: TauncherGlyph,
    label: String,
    value: Float,
    trailingActionLabel: String?,
    onTrailingAction: (() -> Unit)?,
    onValueChange: (Float) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var widthPx by remember { mutableStateOf(1f) }
    val clamped = value.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha)),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onValueChange((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Active fill bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(52.dp)
                    .background(cs.onSurface.copy(alpha = 0.16f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TauncherIcon(glyph = glyph, tint = cs.onSurface, size = 18.dp)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trailingActionLabel != null && onTrailingAction != null) {
                    Surface(
                        shape = CircleShape,
                        color = cs.surface.copy(alpha = 0.7f),
                        modifier = Modifier.clickable(onClick = onTrailingAction),
                    ) {
                        Text(
                            text = trailingActionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemPanelButton(
    glyph: TauncherGlyph,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TauncherIcon(glyph = glyph, tint = cs.onSurface, size = 18.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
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
