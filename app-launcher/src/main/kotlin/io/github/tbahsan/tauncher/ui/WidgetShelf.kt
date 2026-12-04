package io.github.tbahsan.tauncher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import io.github.tbahsan.tauncher.theming.calendar.CalendarEngine
import io.github.tbahsan.tauncher.theming.calendar.PrayerSolarEngine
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
 * Tauncher's Monochrome Geometry widget stack (§2 rows 21, 23, 26):
 * swipe horizontally across up to 4 stacked built-in widgets, long-press
 * any card to cycle its per-widget background override (Inherit -> None ->
 * Soft -> Solid). Transparent by default.
 */
@Composable
fun WidgetStackShelf(
    layout: HomeLayout,
    settings: LauncherSettings,
    now: LocalTime,
    today: LocalDate,
    battery: BatteryState,
    network: NetworkKind,
    reduceMotion: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onCycleBgOverride: (String) -> Unit,
    onRemoveHostWidget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeKinds = remember(layout.widgetStack, settings.prayerTimesEnabled) {
        val parsed = layout.widgetStack.mapNotNull { name ->
            BuiltInWidgetKind.entries.firstOrNull { it.name == name }
        }.filter { kind ->
            kind != BuiltInWidgetKind.PRAYER_QIBLA || settings.prayerTimesEnabled
        }
        parsed.ifEmpty { listOf(BuiltInWidgetKind.TRIPLE_CALENDAR) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val pagerState = rememberPagerState(pageCount = { activeKinds.size })
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
        ) { index ->
            val kind = activeKinds[index]
            val override = layout.widgetBgOverrides[kind.name] ?: WidgetBgOverride.INHERIT
            val effectiveBg = when (override) {
                WidgetBgOverride.INHERIT -> settings.widgetBackground
                WidgetBgOverride.TRANSPARENT -> WidgetBackground.TRANSPARENT
                WidgetBgOverride.SOFT_SCRIM -> WidgetBackground.SOFT_SCRIM
                WidgetBgOverride.SOLID_CARD -> WidgetBackground.SOLID_CARD
            }
            WidgetSurfaceCard(
                background = effectiveBg,
                onLongClick = { onCycleBgOverride(kind.name) },
            ) {
                when (kind) {
                    BuiltInWidgetKind.ANALOG_CLOCK -> AnalogClockWidgetContent(
                        now = now,
                        style = settings.analogClockStyle,
                        sketch = settings.widgetSkin == WidgetSkin.SKETCH_MATCH,
                        timeFormatter = rememberClockFormatter(settings.clockTimeFormat),
                    )

                    BuiltInWidgetKind.TRIPLE_CALENDAR -> TripleCalendarWidgetContent(
                        today = today,
                        activeSystem = settings.calendarSystem,
                    )

                    BuiltInWidgetKind.MOON_SUN -> MoonSunWidgetContent(
                        today = today,
                        cityId = settings.prayerCityId,
                        sketch = settings.widgetSkin == WidgetSkin.SKETCH_MATCH,
                        timeFormatter = rememberClockFormatter(settings.clockTimeFormat),
                    )

                    BuiltInWidgetKind.BATTERY -> BatteryWidgetContent(
                        battery = battery,
                        network = network,
                        sketch = settings.widgetSkin == WidgetSkin.SKETCH_MATCH,
                        motionScale = settings.motionScale,
                        reduceMotion = reduceMotion,
                    )

                    BuiltInWidgetKind.PRAYER_QIBLA -> PrayerQiblaWidgetContent(
                        today = today,
                        now = now,
                        settings = settings,
                        sketch = settings.widgetSkin == WidgetSkin.SKETCH_MATCH,
                        timeFormatter = rememberClockFormatter(settings.clockTimeFormat),
                    )
                }
            }
        }

        if (activeKinds.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(activeKinds.size) { i ->
                    val selected = i == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(if (selected) 6.dp else 4.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 0.75f else 0.25f),
                            ),
                    )
                }
            }
        }

        if (appWidgetHost != null && appWidgetManager != null && layout.hostWidgetIds.isNotEmpty()) {
            var removeCandidate by remember { mutableStateOf<Int?>(null) }
            for (widgetId in layout.hostWidgetIds.take(2)) {
                val info = remember(widgetId) { runCatching { appWidgetManager.getAppWidgetInfo(widgetId) }.getOrNull() }
                if (info != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DesignTokens.WidgetCorner)),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val hostView = appWidgetHost.createView(ctx, widgetId, info)
                                hostView.setAppWidget(widgetId, info)
                                hostView.updateAppWidgetOptions(Bundle())
                                FrameLayout(ctx).apply { addView(hostView) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                        )
                        val removeLabel = stringResource(R.string.widget_remove_title)
                        Text(
                            text = "×",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                .semantics { contentDescription = removeLabel }
                                .clickable { removeCandidate = widgetId }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            removeCandidate?.let { id ->
                AlertDialog(
                    onDismissRequest = { removeCandidate = null },
                    title = { Text(stringResource(R.string.widget_remove_title)) },
                    confirmButton = {
                        TextButton(onClick = {
                            onRemoveHostWidget(id)
                            removeCandidate = null
                        }) { Text(stringResource(R.string.remove_from_home)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { removeCandidate = null }) {
                            Text(stringResource(R.string.cancel))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun WidgetSurfaceCard(
    background: WidgetBackground,
    onLongClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val containerColor = when (background) {
        WidgetBackground.TRANSPARENT -> Color.Transparent
        WidgetBackground.SOFT_SCRIM -> cs.surface.copy(alpha = 0.42f)
        WidgetBackground.SOLID_CARD -> cs.surface.copy(alpha = 0.94f)
    }
    val border = if (background == WidgetBackground.SOLID_CARD) {
        BorderStroke(1.dp, cs.outline.copy(alpha = 0.28f))
    } else {
        null
    }
    Surface(
        shape = RoundedCornerShape(DesignTokens.WidgetCorner),
        color = containerColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DesignTokens.WidgetCorner))
            .combinedClickable(onClick = {}, onLongClick = onLongClick),
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            content()
        }
    }
}

@Composable
private fun AnalogClockWidgetContent(
    now: LocalTime,
    style: AnalogClockStyle,
    sketch: Boolean,
    timeFormatter: DateTimeFormatter,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val analogDesc = stringResource(R.string.widget_analog_cd, now.format(timeFormatter))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(64.dp)
                .semantics { contentDescription = analogDesc },
        ) {
            val r = size.minDimension / 2f - 3.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            val strokeW = if (sketch) 1.5.dp.toPx() else 1.25.dp.toPx()

            drawCircle(color = ink, radius = r, center = c, style = Stroke(width = strokeW))
            if (sketch) {
                drawCircle(color = ink.copy(alpha = 0.35f), radius = r - 1.5.dp.toPx(), center = Offset(c.x + 0.6f, c.y + 0.5f), style = Stroke(width = 0.8.dp.toPx()))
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
                    for (i in 0..3) {
                        val a1 = Math.toRadians(45.0 + 90.0 * i)
                        val a2 = Math.toRadians(90.0 * i)
                        val p1 = Offset(c.x + (starR * cos(a1)).toFloat(), c.y + (starR * sin(a1)).toFloat())
                        val p2 = Offset(c.x + (starR * cos(a2)).toFloat(), c.y + (starR * sin(a2)).toFloat())
                        if (i == 0) { sq1.moveTo(p1.x, p1.y); sq2.moveTo(p2.x, p2.y) } else { sq1.lineTo(p1.x, p1.y); sq2.lineTo(p2.x, p2.y) }
                    }
                    sq1.close(); sq2.close()
                    drawPath(sq1, color = ink.copy(alpha = 0.35f), style = Stroke(width = 1.dp.toPx()))
                    drawPath(sq2, color = ink.copy(alpha = 0.35f), style = Stroke(width = 1.dp.toPx()))
                }

                AnalogClockStyle.ARC -> {
                    val sweep = (now.minute / 60f) * 360f
                    drawArc(
                        color = ink,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.82f, c.y - r * 0.82f),
                        size = Size(r * 1.64f, r * 1.64f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            val minAngle = Math.toRadians(now.minute * 6.0 - 90.0)
            val hrAngle = Math.toRadians(((now.hour % 12) + now.minute / 60.0) * 30.0 - 90.0)
            drawLine(
                color = ink,
                start = c,
                end = Offset(c.x + (r * 0.52f * cos(hrAngle)).toFloat(), c.y + (r * 0.52f * sin(hrAngle)).toFloat()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ink,
                start = c,
                end = Offset(c.x + (r * 0.78f * cos(minAngle)).toFloat(), c.y + (r * 0.78f * sin(minAngle)).toFloat()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = ink, radius = 2.2.dp.toPx(), center = c)
        }

        val styleLabel = stringResource(
            when (style) {
                AnalogClockStyle.INDEX -> R.string.analog_index
                AnalogClockStyle.NUMERALS -> R.string.analog_numerals
                AnalogClockStyle.GIRIH -> R.string.analog_girih
                AnalogClockStyle.ARC -> R.string.analog_arc
            },
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = now.format(timeFormatter),
                style = MaterialTheme.typography.titleLarge,
                color = ink,
            )
            Text(
                text = stringResource(R.string.widget_analog_subtitle, styleLabel),
                style = MaterialTheme.typography.labelSmall,
                color = muted,
            )
        }
    }
}

@Composable
private fun TripleCalendarWidgetContent(
    today: LocalDate,
    activeSystem: CalendarSystem,
) {
    val locale = Locale.getDefault()
    val rows = remember(today, locale) {
        listOf(
            CalendarSystem.GREGORIAN to CalendarEngine.format(CalendarSystem.GREGORIAN, today, locale),
            CalendarSystem.HIJRI to CalendarEngine.format(CalendarSystem.HIJRI, today, locale),
            CalendarSystem.BANGLA to CalendarEngine.format(CalendarSystem.BANGLA, today, locale),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((sys, text) in rows) {
            val active = sys == activeSystem
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
    val solar = remember(today, city) { PrayerSolarEngine.compute(today, city) }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val moonName = stringResource(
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
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = moonName },
        ) {
            val r = size.minDimension / 2f - 2.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = ink,
                radius = r,
                center = c,
                style = Stroke(width = if (sketch) 1.6.dp.toPx() else 1.25.dp.toPx()),
            )
            val sweep = (moon.illumination.toFloat().coerceIn(0.05f, 1f)) * 180f
            drawArc(
                color = ink.copy(alpha = 0.85f),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2f, r * 2f),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "$moonName · ${(moon.illumination * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${city.name} · ↑ ${solar.sunrise.format(timeFormatter)}  ↓ ${solar.maghrib.format(timeFormatter)}",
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
    motionScale: Float,
    reduceMotion: Boolean,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val pulseMs = MotionTokens.durationMs(900, motionScale, reduceMotion)
    val boltAlpha = if (battery.charging && pulseMs > 0) {
        val transition = rememberInfiniteTransition(label = "chargeBoltPulse")
        val anim by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseMs),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "chargeBoltAlpha",
        )
        anim
    } else {
        1f
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 44.dp, height = 22.dp)) {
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
                    style = MaterialTheme.typography.titleMedium,
                    color = ink,
                )
                if (battery.charging) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "⚡ ${stringResource(R.string.qs_battery_charging)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.copy(alpha = boltAlpha),
                    )
                }
            }
            val networkLabel = stringResource(
                when (network) {
                    NetworkKind.Wifi -> R.string.network_wifi
                    NetworkKind.Mobile -> R.string.network_mobile
                    NetworkKind.Ethernet -> R.string.network_ethernet
                    NetworkKind.Vpn -> R.string.network_vpn
                    NetworkKind.Offline -> R.string.network_offline
                },
            )
            Text(
                text = networkLabel,
                style = MaterialTheme.typography.labelSmall,
                color = muted,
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
    val city = remember(settings.prayerCityId) { PrayerSolarEngine.cityById(settings.prayerCityId) }
    val times = remember(today, city, settings.prayerMethod, settings.hanafiAsr) {
        PrayerSolarEngine.compute(today, city, settings.prayerMethod, settings.hanafiAsr)
    }
    val qibla = remember(city) { PrayerSolarEngine.qibla(city.latitude, city.longitude) }
    val (nextId, nextTime) = remember(times, now) { PrayerSolarEngine.nextPrayerId(times, now) }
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
        modifier = Modifier.fillMaxWidth(),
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
            drawCircle(color = ink, radius = r, center = c, style = Stroke(width = if (sketch) 1.5.dp.toPx() else 1.2.dp.toPx()))
            val rad = (qibla.bearingDegrees - 90.0) * PI / 180.0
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
                style = MaterialTheme.typography.bodySmall,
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
