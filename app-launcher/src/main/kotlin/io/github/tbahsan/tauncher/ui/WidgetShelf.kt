package io.github.tbahsan.tauncher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import android.widget.FrameLayout
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AgendaEvent
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.CalendarAgendaRepository
import io.github.tbahsan.tauncher.data.GridPlacement
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.PlacementKind
import io.github.tbahsan.tauncher.data.WeatherRepository
import io.github.tbahsan.tauncher.data.WeatherSnapshot
import io.github.tbahsan.tauncher.service.NotificationBadgeStore
import io.github.tbahsan.tauncher.service.TauncherNotificationListener
import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.SketchGraphics
import io.github.tbahsan.tauncher.theming.TripleCalendarLayout
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import io.github.tbahsan.tauncher.theming.calendar.CalendarEngine
import io.github.tbahsan.tauncher.theming.calendar.PrayerSolarEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun rememberClockFormatter(clockTimeFormat: ClockTimeFormat): DateTimeFormatter {
    val context = LocalContext.current
    val use24h = when (clockTimeFormat) {
        ClockTimeFormat.SYSTEM -> DateFormat.is24HourFormat(context)
        ClockTimeFormat.H24 -> true
        ClockTimeFormat.H12 -> false
    }
    val locale = Locale.getDefault()
    return remember(use24h, locale) {
        DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", locale)
    }
}

@Composable
internal fun localizedPrayerName(id: PrayerSolarEngine.PrayerId): String = stringResource(
    when (id) {
        PrayerSolarEngine.PrayerId.FAJR -> R.string.prayer_fajr
        PrayerSolarEngine.PrayerId.DHUHR -> R.string.prayer_dhuhr
        PrayerSolarEngine.PrayerId.ASR -> R.string.prayer_asr
        PrayerSolarEngine.PrayerId.MAGHRIB -> R.string.prayer_maghrib
        PrayerSolarEngine.PrayerId.ISHA -> R.string.prayer_isha
    },
)

/**
 * Renders one grid-placed widget (built-in or system AppWidget) inside its `(spanCols × spanRows)`
 * home slot, honoring per-widget background, per-widget Sketch vs Crisp skin, and Edit Mode controls.
 */
@Composable
fun GridWidgetCard(
    placement: GridPlacement,
    layout: HomeLayout,
    settings: LauncherSettings,
    now: LocalTime,
    today: LocalDate,
    battery: BatteryState,
    network: NetworkKind,
    reduceMotion: Boolean,
    editMode: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onOpenControls: () -> Unit,
    onOpenSearchDrawer: () -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onPickPhotoForWidget: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val overrideBg = layout.widgetBgOverrides[placement.id]
        ?: layout.widgetBgOverrides[placement.key]
        ?: WidgetBgOverride.INHERIT
    val effectiveBg = when (overrideBg) {
        WidgetBgOverride.INHERIT -> settings.widgetBackground
        WidgetBgOverride.TRANSPARENT -> WidgetBackground.TRANSPARENT
        WidgetBgOverride.SOFT_SCRIM -> WidgetBackground.SOFT_SCRIM
        WidgetBgOverride.SOLID_CARD -> WidgetBackground.SOLID_CARD
    }
    val effectiveSkin = layout.widgetSkinOverrides[placement.id] ?: settings.widgetSkin
    val sketch = effectiveSkin == WidgetSkin.SKETCH_MATCH

    val containerColor = when (effectiveBg) {
        WidgetBackground.TRANSPARENT -> if (editMode) cs.surface.copy(alpha = 0.25f) else Color.Transparent
        WidgetBackground.SOFT_SCRIM -> cs.surface.copy(alpha = 0.45f)
        WidgetBackground.SOLID_CARD -> cs.surface.copy(alpha = 0.94f)
    }
    val crispBorder = when {
        editMode && !sketch -> BorderStroke(1.2.dp, cs.onSurface.copy(alpha = 0.45f))
        effectiveBg == WidgetBackground.SOLID_CARD && !sketch -> BorderStroke(1.dp, cs.outline.copy(alpha = 0.28f))
        else -> null
    }
    val corner = RoundedCornerShape(DesignTokens.WidgetCorner)

    var editingNote by remember { mutableStateOf(false) }
    var noteDraft by remember(layout.quickNote) { mutableStateOf(layout.quickNote) }

    Surface(
        shape = corner,
        color = containerColor,
        border = crispBorder,
        modifier = modifier
            .fillMaxSize()
            .clip(corner)
            .drawBehind {
                if (sketch) {
                    with(SketchGraphics) {
                        drawSketchRoundedFrame(
                            color = cs.onSurface,
                            cornerRadiusPx = DesignTokens.WidgetCorner.toPx(),
                            alpha = if (editMode) 0.85f else 0.68f,
                        )
                    }
                }
            }
            .combinedClickable(
                onClick = {
                    if (editMode) {
                        onOpenControls()
                    } else if (placement.kind == PlacementKind.BUILT_IN_WIDGET) {
                        when (placement.key) {
                            BuiltInWidgetKind.SEARCH_BAR.name -> onOpenSearchDrawer()
                            BuiltInWidgetKind.QUICK_NOTE.name -> editingNote = true
                            BuiltInWidgetKind.AGENDA.name -> onRequestCalendarPermission()
                            BuiltInWidgetKind.PHOTOS.name -> onPickPhotoForWidget(placement.id)
                        }
                    }
                },
                onLongClick = onOpenControls,
            ),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            when (placement.kind) {
                PlacementKind.BUILT_IN_WIDGET -> {
                    val kind = BuiltInWidgetKind.entries.firstOrNull { it.name == placement.key }
                    when (kind) {
                        BuiltInWidgetKind.ANALOG_CLOCK -> AnalogClockWidgetContent(
                            now = now,
                            style = settings.analogClockStyle,
                            sketch = sketch,
                            compact = placement.spanCols <= 2,
                            timeFormatter = rememberClockFormatter(settings.clockTimeFormat),
                        )

                        BuiltInWidgetKind.TRIPLE_CALENDAR -> TripleCalendarWidgetContent(
                            today = today,
                            activeSystem = settings.calendarSystem,
                            layoutMode = settings.tripleCalendarLayout,
                            sketch = sketch,
                        )

                        BuiltInWidgetKind.MOON_SUN -> MoonSunWidgetContent(
                            today = today,
                            cityId = settings.prayerCityId,
                            sketch = sketch,
                            timeFormatter = rememberClockFormatter(settings.clockTimeFormat),
                        )

                        BuiltInWidgetKind.BATTERY -> BatteryWidgetContent(
                            battery = battery,
                            network = network,
                            sketch = sketch,
                            compact = placement.spanCols <= 2,
                            motionScale = settings.motionScale,
                            reduceMotion = reduceMotion,
                        )

                        BuiltInWidgetKind.PRAYER_QIBLA -> PrayerQiblaWidgetContent(
                            today = today,
                            now = now,
                            settings = settings,
                            sketch = sketch,
                            timeFormatter = rememberClockFormatter(settings.clockTimeFormat),
                        )

                        BuiltInWidgetKind.WEATHER -> WeatherWidgetContent(
                            cityId = settings.prayerCityId,
                            tall = placement.spanRows >= 2,
                            sketch = sketch,
                        )

                        BuiltInWidgetKind.AGENDA -> AgendaWidgetContent(
                            sketch = sketch,
                            onGrantClick = onRequestCalendarPermission,
                        )

                        BuiltInWidgetKind.SEARCH_BAR -> SearchBarWidgetContent(sketch = sketch)

                        BuiltInWidgetKind.QUICK_NOTE -> QuickNoteWidgetContent(
                            note = layout.quickNote,
                            sketch = sketch,
                        )

                        BuiltInWidgetKind.MEDIA -> MediaWidgetContent(
                            sketch = sketch,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                        )

                        BuiltInWidgetKind.PHOTOS -> PhotosWidgetContent(
                            uriString = layout.photoWidgetUris[placement.id],
                            sketch = sketch,
                            onPickPhoto = { onPickPhotoForWidget(placement.id) },
                        )

                        null -> Unit
                    }
                }

                PlacementKind.HOST_WIDGET -> {
                    val widgetId = placement.key.toIntOrNull()
                    val info = remember(widgetId) {
                        if (widgetId != null && appWidgetManager != null) {
                            runCatching { appWidgetManager.getAppWidgetInfo(widgetId) }.getOrNull()
                        } else null
                    }
                    if (widgetId != null && info != null && appWidgetHost != null) {
                        AndroidView(
                            factory = { ctx ->
                                val hostView = appWidgetHost.createView(ctx, widgetId, info)
                                hostView.setAppWidget(widgetId, info)
                                hostView.updateAppWidgetOptions(Bundle())
                                FrameLayout(ctx).apply { addView(hostView) }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.widget_unavailable),
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                else -> Unit
            }

            if (editMode) {
                Surface(
                    shape = CircleShape,
                    color = cs.onSurface,
                    contentColor = cs.surface,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clickable(onClick = onOpenControls),
                ) {
                    Text(
                        text = "${placement.spanCols}×${placement.spanRows}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }

    if (editingNote) {
        AlertDialog(
            onDismissRequest = { editingNote = false },
            title = { Text(stringResource(R.string.widget_kind_note)) },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(400) },
                    label = { Text(stringResource(R.string.widget_note_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveQuickNote(noteDraft)
                    editingNote = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/**
 * Widget Controls Modal (Resize W×H, Background override, Skin override, Remove).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetControlDialog(
    placement: GridPlacement,
    layout: HomeLayout,
    maxCols: Int,
    maxRows: Int,
    onDismiss: () -> Unit,
    onResize: (Int, Int) -> Unit,
    onSetBgOverride: (WidgetBgOverride) -> Unit,
    onSetSkinOverride: (WidgetSkin?) -> Unit,
    onPickPhotoForWidget: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val currentBg = layout.widgetBgOverrides[placement.id] ?: WidgetBgOverride.INHERIT
    val currentSkin = layout.widgetSkinOverrides[placement.id]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.widget_controls_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.widget_resize_label, placement.spanCols, placement.spanRows),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.widget_width_short), style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(
                        enabled = placement.spanCols > 1,
                        onClick = { onResize(placement.spanCols - 1, placement.spanRows) },
                    ) { Text("−") }
                    OutlinedButton(
                        enabled = placement.spanCols < maxCols,
                        onClick = { onResize(placement.spanCols + 1, placement.spanRows) },
                    ) { Text("+") }
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.widget_height_short), style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(
                        enabled = placement.spanRows > 1,
                        onClick = { onResize(placement.spanCols, placement.spanRows - 1) },
                    ) { Text("−") }
                    OutlinedButton(
                        enabled = placement.spanRows < minOf(maxRows, 3),
                        onClick = { onResize(placement.spanCols, placement.spanRows + 1) },
                    ) { Text("+") }
                }

                Text(stringResource(R.string.settings_widget_bg), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (bg in WidgetBgOverride.entries) {
                        TauncherOptionPill(
                            label = bg.label,
                            selected = currentBg == bg,
                            onClick = { onSetBgOverride(bg) },
                        )
                    }
                }

                if (placement.kind == PlacementKind.BUILT_IN_WIDGET) {
                    Text(stringResource(R.string.settings_widget_skin), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TauncherOptionPill(
                            label = stringResource(R.string.widget_bg_inherit),
                            selected = currentSkin == null,
                            onClick = { onSetSkinOverride(null) },
                        )
                        for (sk in WidgetSkin.entries) {
                            TauncherOptionPill(
                                label = sk.label,
                                selected = currentSkin == sk,
                                onClick = { onSetSkinOverride(sk) },
                            )
                        }
                    }
                    if (placement.key == BuiltInWidgetKind.PHOTOS.name) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onPickPhotoForWidget(placement.id)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.widget_photos_pick))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
        dismissButton = {
            TextButton(onClick = {
                onRemove()
                onDismiss()
            }) { Text(stringResource(R.string.remove_from_home)) }
        },
    )
}

/**
 * Widget Picker Sheet opened from Home Edit Mode -> Widgets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    maxCols: Int,
    onDismiss: () -> Unit,
    onAddBuiltInWidget: (BuiltInWidgetKind, Int, Int) -> Unit,
    onAddSystemWidget: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.widget_picker_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.widget_picker_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )

            for (kind in BuiltInWidgetKind.entries) {
                val cols = kind.defaultCols.coerceAtMost(maxCols)
                val rows = kind.defaultRows
                val glyph = when (kind) {
                    BuiltInWidgetKind.ANALOG_CLOCK -> TauncherGlyph.CLOCK
                    BuiltInWidgetKind.TRIPLE_CALENDAR, BuiltInWidgetKind.AGENDA -> TauncherGlyph.CALENDAR
                    BuiltInWidgetKind.MOON_SUN, BuiltInWidgetKind.WEATHER -> TauncherGlyph.WEATHER
                    BuiltInWidgetKind.BATTERY -> TauncherGlyph.DISPLAY
                    BuiltInWidgetKind.PRAYER_QIBLA -> TauncherGlyph.COMPASS
                    BuiltInWidgetKind.SEARCH_BAR -> TauncherGlyph.SEARCH
                    BuiltInWidgetKind.QUICK_NOTE -> TauncherGlyph.NOTE
                    BuiltInWidgetKind.MEDIA -> TauncherGlyph.MEDIA
                    BuiltInWidgetKind.PHOTOS -> TauncherGlyph.WALLPAPER
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onAddBuiltInWidget(kind, cols, rows)
                            onDismiss()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TauncherIcon(glyph = glyph, tint = cs.onSurface, size = 22.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = stringResource(R.string.widget_size_badge, cols, rows),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        TauncherIcon(glyph = TauncherGlyph.PLUS, tint = cs.onSurface, size = 18.dp)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onAddSystemWidget()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.widget_add_system))
            }
        }
    }
}

// --- Built-in Widget Content Renderers ---

@Composable
private fun AnalogClockWidgetContent(
    now: LocalTime,
    style: AnalogClockStyle,
    sketch: Boolean,
    compact: Boolean,
    timeFormatter: DateTimeFormatter,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val analogDesc = stringResource(R.string.widget_analog_cd, now.format(timeFormatter))

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(if (compact) 52.dp else 62.dp)
                .semantics { contentDescription = analogDesc },
        ) {
            val r = size.minDimension / 2f - 3.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            val strokeW = if (sketch) 1.5.dp.toPx() else 1.25.dp.toPx()

            if (sketch) {
                with(SketchGraphics) { drawSketchCircle(ink, c, r, strokeW) }
            } else {
                drawCircle(color = ink, radius = r, center = c, style = Stroke(width = strokeW))
            }

            when (style) {
                AnalogClockStyle.INDEX -> {
                    for (h in 0 until 12) {
                        val a = Math.toRadians(h * 30.0 - 90.0)
                        val inner = if (h % 3 == 0) r * 0.74f else r * 0.85f
                        drawLine(
                            color = ink,
                            start = Offset(c.x + (inner * cos(a)).toFloat(), c.y + (inner * sin(a)).toFloat()),
                            end = Offset(c.x + (r * 0.94f * cos(a)).toFloat(), c.y + (r * 0.94f * sin(a)).toFloat()),
                            strokeWidth = if (h % 3 == 0) strokeW * 1.3f else strokeW * 0.7f,
                            cap = StrokeCap.Round,
                        )
                    }
                }

                AnalogClockStyle.NUMERALS -> {
                    for (q in 0 until 4) {
                        val a = Math.toRadians(q * 90.0 - 90.0)
                        drawCircle(
                            color = ink,
                            radius = 2.dp.toPx(),
                            center = Offset(c.x + (r * 0.82f * cos(a)).toFloat(), c.y + (r * 0.82f * sin(a)).toFloat()),
                        )
                    }
                }

                AnalogClockStyle.GIRIH -> {
                    val starR = r * 0.52f
                    val sq1 = Path()
                    val sq2 = Path()
                    for (i in 0 until 4) {
                        val a1 = Math.toRadians(i * 90.0)
                        val a2 = Math.toRadians(i * 90.0 + 45.0)
                        val p1 = Offset(c.x + (starR * cos(a1)).toFloat(), c.y + (starR * sin(a1)).toFloat())
                        val p2 = Offset(c.x + (starR * cos(a2)).toFloat(), c.y + (starR * sin(a2)).toFloat())
                        if (i == 0) {
                            sq1.moveTo(p1.x, p1.y)
                            sq2.moveTo(p2.x, p2.y)
                        } else {
                            sq1.lineTo(p1.x, p1.y)
                            sq2.lineTo(p2.x, p2.y)
                        }
                    }
                    sq1.close()
                    sq2.close()
                    drawPath(sq1, color = ink.copy(alpha = 0.3f), style = Stroke(width = 0.9.dp.toPx()))
                    drawPath(sq2, color = ink.copy(alpha = 0.3f), style = Stroke(width = 0.9.dp.toPx()))
                }

                AnalogClockStyle.ARC -> {
                    drawArc(
                        color = ink.copy(alpha = 0.35f),
                        startAngle = -90f,
                        sweepAngle = (now.minute / 60f) * 360f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.84f, c.y - r * 0.84f),
                        size = Size(r * 1.68f, r * 1.68f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            val minAngle = Math.toRadians(now.minute * 6.0 - 90.0)
            val hrAngle = Math.toRadians(((now.hour % 12) + now.minute / 60.0) * 30.0 - 90.0)
            val hrEnd = Offset(c.x + (r * 0.52f * cos(hrAngle)).toFloat(), c.y + (r * 0.52f * sin(hrAngle)).toFloat())
            val minEnd = Offset(c.x + (r * 0.78f * cos(minAngle)).toFloat(), c.y + (r * 0.78f * sin(minAngle)).toFloat())
            if (sketch) {
                with(SketchGraphics) {
                    drawSketchLine(ink, c, hrEnd, 2.3.dp.toPx())
                    drawSketchLine(ink, c, minEnd, 1.5.dp.toPx())
                }
            } else {
                drawLine(ink, c, hrEnd, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(ink, c, minEnd, strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(color = ink, radius = 2.4.dp.toPx(), center = c)
        }
        if (!compact) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = now.format(timeFormatter),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                    ),
                    color = ink,
                )
                Text(
                    text = stringResource(R.string.widget_analog_subtitle, style.label),
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                )
            }
        }
    }
}

@Composable
private fun TripleCalendarWidgetContent(
    today: LocalDate,
    activeSystem: CalendarSystem,
    layoutMode: TripleCalendarLayout,
    sketch: Boolean,
) {
    val locale = Locale.getDefault()
    val entries = remember(today, locale) {
        listOf(
            Triple(CalendarSystem.GREGORIAN, CalendarEngine.format(CalendarSystem.GREGORIAN, today, locale), "GRG"),
            Triple(CalendarSystem.HIJRI, CalendarEngine.format(CalendarSystem.HIJRI, today, locale), "HJR"),
            Triple(CalendarSystem.BANGLA, CalendarEngine.format(CalendarSystem.BANGLA, today, locale), "BNG"),
        )
    }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val family = if (sketch) FontFamily.Serif else FontFamily.Default

    when (layoutMode) {
        TripleCalendarLayout.ROWS -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                for ((sys, text, tag) in entries) {
                    val active = sys == activeSystem
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tag, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = muted)
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = family,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (active) ink else muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        TripleCalendarLayout.COLUMNS -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((sys, text, tag) in entries) {
                    val active = sys == activeSystem
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tag, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = muted)
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = family,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (active) ink else muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        TripleCalendarLayout.LINES -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Text(
                    text = entries.joinToString("  ·  ") { it.second },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = family),
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MoonSunWidgetContent(
    today: LocalDate,
    cityId: String,
    sketch: Boolean,
    timeFormatter: DateTimeFormatter,
) {
    val moon = remember(today) { CalendarEngine.moonPhase(today) }
    val city = remember(cityId) { PrayerSolarEngine.cityById(cityId) }
    val times = remember(today, city) { PrayerSolarEngine.compute(today, city) }
    val moonPct = (moon.illumination * 100).roundToInt()
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val phaseName = stringResource(
        when (moon.phaseIndex) {
            0 -> R.string.moon_phase_0
            1 -> R.string.moon_phase_1
            2 -> R.string.moon_phase_2
            3 -> R.string.moon_phase_3
            4 -> R.string.moon_phase_4
            5 -> R.string.moon_phase_5
            6 -> R.string.moon_phase_6
            else -> R.string.moon_phase_7
        },
    )

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val r = size.minDimension / 2f - 2.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            if (sketch) {
                with(SketchGraphics) { drawSketchCircle(ink, c, r, 1.5.dp.toPx()) }
            } else {
                drawCircle(color = ink, radius = r, center = c, style = Stroke(width = 1.3.dp.toPx()))
            }
            val sweep = (moon.illumination.toFloat().coerceIn(0.05f, 1f)) * 360f
            drawArc(
                color = ink,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f),
                size = Size(r * 1.44f, r * 1.44f),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "$phaseName · $moonPct%",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${city.name} · ☀ ${times.sunrise.format(timeFormatter)} → ${times.maghrib.format(timeFormatter)}",
                style = MaterialTheme.typography.labelSmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatteryWidgetContent(
    battery: BatteryState,
    network: NetworkKind,
    sketch: Boolean,
    compact: Boolean,
    motionScale: Float,
    reduceMotion: Boolean,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val pulseMs = MotionTokens.durationMs(900, motionScale, reduceMotion)
    val boltAlpha = if (battery.charging && pulseMs > 0) {
        val transition = rememberInfiniteTransition(label = "chargePulse")
        val anim by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(pulseMs), RepeatMode.Reverse),
            label = "boltAlpha",
        )
        anim
    } else {
        1f
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(modifier = Modifier.size(width = if (compact) 36.dp else 44.dp, height = 20.dp)) {
            val stroke = if (sketch) 1.6.dp.toPx() else 1.3.dp.toPx()
            val w = size.width - 4.dp.toPx()
            drawRoundRect(
                color = ink,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(w - stroke, size.height - stroke),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                style = Stroke(width = stroke),
            )
            val fillW = ((w - stroke * 4f) * (battery.percent.coerceIn(0, 100) / 100f)).coerceAtLeast(0f)
            if (fillW > 1f) {
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(stroke * 2f, stroke * 2f),
                    size = Size(fillW, size.height - stroke * 4f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                )
            }
            drawRect(
                color = ink,
                topLeft = Offset(w + 1.dp.toPx(), size.height * 0.3f),
                size = Size(2.5.dp.toPx(), size.height * 0.4f),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.battery_percent, battery.percent),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = if (sketch) FontFamily.Monospace else FontFamily.Default,
                    ),
                    color = ink,
                )
                if (battery.charging) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "⚡",
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.copy(alpha = boltAlpha),
                    )
                }
            }
            val subText = if (battery.charging) {
                val minsLeft = ((100 - battery.percent).coerceAtLeast(1) * 1.1f).roundToInt()
                stringResource(R.string.widget_battery_eta, minsLeft)
            } else {
                stringResource(
                    when (network) {
                        NetworkKind.Wifi -> R.string.network_wifi
                        NetworkKind.Mobile -> R.string.network_mobile
                        NetworkKind.Ethernet -> R.string.network_ethernet
                        NetworkKind.Vpn -> R.string.network_vpn
                        NetworkKind.Offline -> R.string.network_offline
                    },
                )
            }
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrayerQiblaWidgetContent(
    today: LocalDate,
    now: LocalTime,
    settings: LauncherSettings,
    sketch: Boolean,
    timeFormatter: DateTimeFormatter,
) {
    val context = LocalContext.current
    val city = remember(settings.prayerCityId) { PrayerSolarEngine.cityById(settings.prayerCityId) }
    val times = remember(today, city, settings.prayerMethod, settings.hanafiAsr) {
        PrayerSolarEngine.compute(today, city, settings.prayerMethod, settings.hanafiAsr)
    }
    val qibla = remember(city) { PrayerSolarEngine.qibla(city.latitude, city.longitude) }
    val (nextId, nextTime) = remember(times, now) { PrayerSolarEngine.nextPrayerId(times, now) }

    // Live device compass rotation (zero permissions via SensorManager rotation vector)
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sm == null || rotSensor == null) {
            onDispose {}
        } else {
            val rMat = FloatArray(9)
            val orient = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rMat, event.values)
                    SensorManager.getOrientation(rMat, orient)
                    azimuthDeg = Math.toDegrees(orient[0].toDouble()).toFloat()
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val nextName = localizedPrayerName(nextId)
    val fajrName = localizedPrayerName(PrayerSolarEngine.PrayerId.FAJR)
    val dhuhrName = localizedPrayerName(PrayerSolarEngine.PrayerId.DHUHR)
    val asrName = localizedPrayerName(PrayerSolarEngine.PrayerId.ASR)
    val maghribName = localizedPrayerName(PrayerSolarEngine.PrayerId.MAGHRIB)
    val ishaName = localizedPrayerName(PrayerSolarEngine.PrayerId.ISHA)
    val qiblaStr = "${qibla.bearingDegrees}° ${qibla.cardinal}"
    val qiblaDesc = stringResource(R.string.qibla_short, qiblaStr)
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(38.dp)
                .semantics { contentDescription = qiblaDesc },
        ) {
            val r = size.minDimension / 2f - 2.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            if (sketch) {
                with(SketchGraphics) { drawSketchCircle(ink, c, r, 1.5.dp.toPx()) }
            } else {
                drawCircle(color = ink, radius = r, center = c, style = Stroke(width = 1.2.dp.toPx()))
            }
            val relDeg = qibla.bearingDegrees - azimuthDeg
            val rad = (relDeg - 90.0) * PI / 180.0
            drawLine(
                color = ink,
                start = c,
                end = Offset(c.x + (r * 0.78f * cos(rad)).toFloat(), c.y + (r * 0.78f * sin(rad)).toFloat()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${city.name} · $nextName ${nextTime.format(timeFormatter)} · $qiblaDesc",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$fajrName ${times.fajr.format(timeFormatter)} · $dhuhrName ${times.dhuhr.format(timeFormatter)} · $asrName ${times.asr.format(timeFormatter)} · $maghribName ${times.maghrib.format(timeFormatter)} · $ishaName ${times.isha.format(timeFormatter)}",
                style = MaterialTheme.typography.labelSmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeatherWidgetContent(
    cityId: String,
    tall: Boolean,
    sketch: Boolean,
) {
    val context = LocalContext.current
    val city = remember(cityId) { PrayerSolarEngine.cityById(cityId) }
    var snapshot by remember(cityId) { mutableStateOf<WeatherSnapshot?>(WeatherRepository.loadCached(context)) }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(cityId) {
        snapshot = withContext(Dispatchers.IO) {
            WeatherRepository.fetchIfStale(context, city.name, city.latitude, city.longitude)
        }
    }

    val snap = snapshot
    if (snap == null) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TauncherIcon(TauncherGlyph.WEATHER, tint = ink, size = 22.dp)
            Column {
                Text(city.name, style = MaterialTheme.typography.titleSmall, color = ink)
                Text(stringResource(R.string.widget_weather_offline), style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }
        return
    }

    val ageMin = ((System.currentTimeMillis() - snap.fetchedAtEpochMs) / 60_000L).coerceAtLeast(0L)
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${snap.currentTempC}° · ${snap.cityName}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                ),
                color = ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${WeatherRepository.conditionLabel(snap.weatherCode)} · ${ageMin}m",
                style = MaterialTheme.typography.labelSmall,
                color = muted,
            )
        }
        if (snap.hourly.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (h in snap.hourly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(h.hourLabel, style = MaterialTheme.typography.labelSmall, color = muted)
                        Text("${h.tempC}°", style = MaterialTheme.typography.labelMedium, color = ink)
                    }
                }
            }
        }
        if (tall && snap.daily.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (d in snap.daily.take(3)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.dayLabel, style = MaterialTheme.typography.labelSmall, color = muted)
                        Text("${d.minC}° / ${d.maxC}°", style = MaterialTheme.typography.labelSmall, color = ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaWidgetContent(
    sketch: Boolean,
    onGrantClick: () -> Unit,
) {
    val context = LocalContext.current
    val hasPerm = CalendarAgendaRepository.hasPermission(context)
    var events by remember(hasPerm) { mutableStateOf<List<AgendaEvent>>(emptyList()) }
    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            events = withContext(Dispatchers.IO) { CalendarAgendaRepository.loadUpcoming(context) }
        }
    }

    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        if (!hasPerm) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onGrantClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TauncherIcon(TauncherGlyph.CALENDAR, tint = ink, size = 20.dp)
                Column {
                    Text(stringResource(R.string.widget_kind_agenda), style = MaterialTheme.typography.titleSmall, color = ink)
                    Text(stringResource(R.string.widget_agenda_grant), style = MaterialTheme.typography.labelSmall, color = muted)
                }
            }
        } else if (events.isEmpty()) {
            Text(stringResource(R.string.widget_agenda_empty), style = MaterialTheme.typography.bodySmall, color = muted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (ev in events) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                            ),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(ev.timeLabel, style = MaterialTheme.typography.labelSmall, color = muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBarWidgetContent(sketch: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TauncherIcon(TauncherGlyph.SEARCH, tint = ink, size = 18.dp)
        Text(
            text = stringResource(R.string.search_apps),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
            ),
            color = muted,
        )
    }
}

@Composable
private fun QuickNoteWidgetContent(note: String, sketch: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TauncherIcon(TauncherGlyph.NOTE, tint = muted, size = 14.dp)
            Text(stringResource(R.string.widget_kind_note), style = MaterialTheme.typography.labelSmall, color = muted)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = note.ifBlank { stringResource(R.string.widget_note_empty) },
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
            ),
            color = if (note.isBlank()) muted else ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MediaWidgetContent(
    sketch: Boolean,
    onOpenNotificationAccess: () -> Unit,
) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hasAccess = remember { NotificationBadgeStore.isListenerEnabled(context) }

    var activeController by remember { mutableStateOf<MediaController?>(null) }
    var trackTitle by remember { mutableStateOf("") }
    var trackArtist by remember { mutableStateOf("") }
    var isPlaying by remember { mutableStateOf(false) }

    fun syncFromController(controller: MediaController?) {
        activeController = controller
        val meta = controller?.metadata
        trackTitle = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        trackArtist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        isPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
    }

    DisposableEffect(hasAccess) {
        if (!hasAccess) {
            onDispose {}
        } else {
            val msm = context.getSystemService(MediaSessionManager::class.java)
            val comp = ComponentName(context, TauncherNotificationListener::class.java)
            val sessions = runCatching { msm?.getActiveSessions(comp) }.getOrNull().orEmpty()
            syncFromController(sessions.firstOrNull())

            val listener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
                syncFromController(list?.firstOrNull())
            }
            runCatching { msm?.addOnActiveSessionsChangedListener(listener, comp) }
            onDispose { runCatching { msm?.removeOnActiveSessionsChangedListener(listener) } }
        }
    }

    if (!hasAccess) {
        Row(
            modifier = Modifier.fillMaxSize().clickable(onClick = onOpenNotificationAccess),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TauncherIcon(TauncherGlyph.MEDIA, tint = ink, size = 20.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.widget_kind_media),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                    ),
                    color = ink,
                )
                Text(
                    text = stringResource(R.string.widget_media_grant),
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val ctrl = activeController
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TauncherIcon(TauncherGlyph.MEDIA, tint = ink, size = 20.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = trackTitle.ifBlank { stringResource(R.string.widget_kind_media) },
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = trackArtist.ifBlank { stringResource(R.string.widget_media_hint) },
                style = MaterialTheme.typography.labelSmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (ctrl != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.clickable {
                        runCatching { ctrl.transportControls.skipToPrevious() }
                    },
                ) {
                    Text("‹", style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp))
                }
                Surface(
                    shape = CircleShape,
                    color = ink,
                    contentColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clickable {
                        runCatching {
                            if (isPlaying) ctrl.transportControls.pause() else ctrl.transportControls.play()
                            isPlaying = !isPlaying
                        }
                    },
                ) {
                    Text(
                        text = if (isPlaying) "❚❚" else "▶",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.clickable {
                        runCatching { ctrl.transportControls.skipToNext() }
                    },
                ) {
                    Text("›", style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun PhotosWidgetContent(
    uriString: String?,
    sketch: Boolean,
    onPickPhoto: () -> Unit,
) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(uriString) {
        bitmap = if (uriString.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                var sample = 1
                while (maxDim / sample > 1024) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }?.asImageBitmap()
            }.getOrNull()
        }
    }

    val bmp = bitmap
    if (bmp == null) {
        Column(
            modifier = Modifier.fillMaxSize().clickable(onClick = onPickPhoto),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TauncherIcon(TauncherGlyph.WALLPAPER, tint = ink, size = 22.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.widget_photos_pick),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (sketch) FontFamily.Serif else FontFamily.Default,
                ),
                color = muted,
            )
        }
    } else {
        Image(
            bitmap = bmp,
            contentDescription = stringResource(R.string.widget_kind_photos),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(DesignTokens.SmallWidgetCorner)),
        )
    }
}
