package io.github.tbahsan.tauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.theming.DesignTokens
import kotlin.math.cos
import kotlin.math.sin

enum class TauncherGlyph {
    THEME,
    GIRIH,
    TORCH,
    LOCK,
    ALL_APPS,
    CUSTOMIZE,
    VOLUME,
    BRIGHTNESS,
    WIFI,
    BLUETOOTH,
    DISPLAY,
    SOUND,
    WIDGETS,
    WALLPAPER,
    GRID,
    MOTION,
    SETTINGS,
    SEARCH,
    EDIT,
    INFO,
    TRASH,
    PIN,
    FOLDER,
    PLUS,
    MINUS,
    CLOSE,
    CHECK,
    CLOCK,
    CALENDAR,
    WEATHER,
    NOTE,
    MEDIA,
    COMPASS,
}

/**
 * Lightweight bespoke Monochrome Geometry icons drawn directly via Canvas.
 * Keeps APK tiny (zero external icon-font bloat) while replacing generic chips
 * with crisp 1.5dp architectural linework.
 */
@Composable
fun TauncherIcon(
    glyph: TauncherGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val sw = (w * 0.085f).coerceAtLeast(1.3.dp.toPx())
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            TauncherGlyph.THEME -> {
                drawCircle(tint, radius = w * 0.36f, center = Offset(cx, cy), style = stroke)
                drawArc(
                    color = tint,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - w * 0.36f, cy - w * 0.36f),
                    size = Size(w * 0.72f, w * 0.72f),
                )
            }

            TauncherGlyph.GIRIH -> {
                val r = w * 0.38f
                for (rot in listOf(0.0, 45.0)) {
                    val p = Path()
                    for (i in 0 until 4) {
                        val a = Math.toRadians(rot + i * 90.0)
                        val x = cx + (r * cos(a)).toFloat()
                        val y = cy + (r * sin(a)).toFloat()
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    p.close()
                    drawPath(p, tint, style = stroke)
                }
            }

            TauncherGlyph.TORCH -> {
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.16f)
                    lineTo(w * 0.58f, h * 0.42f)
                    lineTo(w * 0.58f, h * 0.86f)
                    lineTo(w * 0.42f, h * 0.86f)
                    lineTo(w * 0.42f, h * 0.42f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(cx, h * 0.04f), Offset(cx, h * 0.11f), sw, StrokeCap.Round)
            }

            TauncherGlyph.LOCK -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.22f, h * 0.44f),
                    size = Size(w * 0.56f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.1f),
                    style = stroke,
                )
                drawArc(
                    tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.31f, h * 0.16f),
                    size = Size(w * 0.38f, h * 0.46f),
                    style = stroke,
                )
            }

            TauncherGlyph.ALL_APPS, TauncherGlyph.GRID -> {
                val r = w * 0.09f
                val coords = listOf(0.25f, 0.5f, 0.75f)
                for (gx in coords) {
                    for (gy in coords) {
                        drawCircle(tint, radius = r, center = Offset(w * gx, h * gy))
                    }
                }
            }

            TauncherGlyph.CUSTOMIZE -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.70f), Offset(w * 0.82f, h * 0.70f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.36f, h * 0.30f))
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.64f, h * 0.70f))
            }

            TauncherGlyph.VOLUME, TauncherGlyph.SOUND -> {
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.38f)
                    lineTo(w * 0.36f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.20f)
                    lineTo(w * 0.56f, h * 0.80f)
                    lineTo(w * 0.36f, h * 0.62f)
                    lineTo(w * 0.18f, h * 0.62f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawArc(tint, -45f, 90f, false, Offset(w * 0.52f, h * 0.26f), Size(w * 0.30f, h * 0.48f), style = stroke)
            }

            TauncherGlyph.BRIGHTNESS, TauncherGlyph.DISPLAY -> {
                drawCircle(tint, radius = w * 0.20f, center = Offset(cx, cy), style = stroke)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    drawLine(
                        tint,
                        Offset(cx + (w * 0.29f * cos(a)).toFloat(), cy + (w * 0.29f * sin(a)).toFloat()),
                        Offset(cx + (w * 0.41f * cos(a)).toFloat(), cy + (w * 0.41f * sin(a)).toFloat()),
                        sw,
                        StrokeCap.Round,
                    )
                }
            }

            TauncherGlyph.WIFI -> {
                drawArc(tint, 225f, 90f, false, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.72f), style = stroke)
                drawArc(tint, 225f, 90f, false, Offset(w * 0.28f, h * 0.40f), Size(w * 0.44f, h * 0.44f), style = stroke)
                drawCircle(tint, radius = w * 0.065f, center = Offset(cx, h * 0.78f))
            }

            TauncherGlyph.BLUETOOTH -> {
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.32f)
                    lineTo(w * 0.68f, h * 0.68f)
                    lineTo(w * 0.48f, h * 0.86f)
                    lineTo(w * 0.48f, h * 0.14f)
                    lineTo(w * 0.68f, h * 0.32f)
                    lineTo(w * 0.32f, h * 0.68f)
                }
                drawPath(p, tint, style = stroke)
            }

            TauncherGlyph.WIDGETS -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.30f), CornerRadius(w * 0.08f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.56f), Size(w * 0.32f, h * 0.30f), CornerRadius(w * 0.08f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.54f, h * 0.56f), Size(w * 0.32f, h * 0.30f), CornerRadius(w * 0.08f), style = stroke)
            }

            TauncherGlyph.WALLPAPER -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.64f), CornerRadius(w * 0.08f), style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.72f)
                    lineTo(w * 0.42f, h * 0.46f)
                    lineTo(w * 0.58f, h * 0.64f)
                    lineTo(w * 0.68f, h * 0.52f)
                    lineTo(w * 0.80f, h * 0.72f)
                }
                drawPath(p, tint, style = stroke)
            }

            TauncherGlyph.MOTION -> {
                drawArc(tint, 200f, 140f, false, Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.60f), style = stroke)
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.76f, h * 0.44f))
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.22f, h * 0.54f), alpha = 0.5f)
            }

            TauncherGlyph.SETTINGS -> {
                drawCircle(tint, radius = w * 0.18f, center = Offset(cx, cy), style = stroke)
                drawCircle(tint, radius = w * 0.36f, center = Offset(cx, cy), style = stroke)
            }

            TauncherGlyph.SEARCH -> {
                drawCircle(tint, radius = w * 0.26f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
                drawLine(tint, Offset(w * 0.63f, h * 0.63f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
            }

            TauncherGlyph.EDIT -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.78f)
                    lineTo(w * 0.26f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.32f)
                    lineTo(w * 0.40f, h * 0.74f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            TauncherGlyph.INFO -> {
                drawCircle(tint, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
                drawCircle(tint, radius = w * 0.055f, center = Offset(cx, h * 0.32f))
                drawLine(tint, Offset(cx, h * 0.46f), Offset(cx, h * 0.70f), sw, StrokeCap.Round)
            }

            TauncherGlyph.TRASH -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), sw, StrokeCap.Round)
                drawRoundRect(tint, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.56f), CornerRadius(w * 0.06f), style = stroke)
            }

            TauncherGlyph.PIN -> {
                drawCircle(tint, radius = w * 0.18f, center = Offset(cx, h * 0.34f), style = stroke)
                drawLine(tint, Offset(cx, h * 0.52f), Offset(cx, h * 0.84f), sw, StrokeCap.Round)
            }

            TauncherGlyph.FOLDER -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.24f)
                    lineTo(w * 0.44f, h * 0.24f)
                    lineTo(w * 0.52f, h * 0.34f)
                    lineTo(w * 0.86f, h * 0.34f)
                    lineTo(w * 0.86f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.78f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            TauncherGlyph.PLUS -> {
                drawLine(tint, Offset(cx, h * 0.20f), Offset(cx, h * 0.80f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, cy), Offset(w * 0.80f, cy), sw, StrokeCap.Round)
            }

            TauncherGlyph.MINUS -> {
                drawLine(tint, Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), sw, StrokeCap.Round)
            }

            TauncherGlyph.CLOSE -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), sw, StrokeCap.Round)
            }

            TauncherGlyph.CHECK -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.74f)
                    lineTo(w * 0.80f, h * 0.28f)
                }
                drawPath(p, tint, style = stroke)
            }

            TauncherGlyph.CLOCK -> {
                drawCircle(tint, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
                drawLine(tint, Offset(cx, cy), Offset(cx, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx, cy), Offset(w * 0.68f, cy), sw, StrokeCap.Round)
            }

            TauncherGlyph.CALENDAR -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.62f), CornerRadius(w * 0.08f), style = stroke)
                drawLine(tint, Offset(w * 0.16f, h * 0.40f), Offset(w * 0.84f, h * 0.40f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.28f), sw, StrokeCap.Round)
            }

            TauncherGlyph.WEATHER -> {
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.38f, h * 0.38f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.48f), Size(w * 0.56f, h * 0.28f), CornerRadius(w * 0.14f), style = stroke)
            }

            TauncherGlyph.NOTE -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.16f), Size(w * 0.64f, h * 0.68f), CornerRadius(w * 0.08f), style = stroke)
                drawLine(tint, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.70f, h * 0.38f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.54f), Offset(w * 0.62f, h * 0.54f), sw, StrokeCap.Round)
            }

            TauncherGlyph.MEDIA -> {
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.50f)
                    lineTo(w * 0.32f, h * 0.78f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            TauncherGlyph.COMPASS -> {
                drawCircle(tint, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.32f)
                    lineTo(w * 0.46f, h * 0.54f)
                    lineTo(w * 0.38f, h * 0.68f)
                    lineTo(w * 0.54f, h * 0.46f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
        }
    }
}

/**
 * Bespoke Monochrome Geometry option pill replacing generic Material FilterChips
 * across Live Customize Studio, Advanced Settings, Widget Controls, and Drawer.
 */
@Composable
fun TauncherOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingGlyph: TauncherGlyph? = null,
) {
    val cs = MaterialTheme.colorScheme
    val bg = if (selected) cs.onSurface else cs.surfaceVariant.copy(alpha = 0.52f)
    val fg = if (selected) cs.surface else cs.onSurface
    val border = if (selected) null else BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = border,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingGlyph != null) {
                TauncherIcon(glyph = leadingGlyph, tint = fg, size = 14.dp)
            } else if (selected) {
                TauncherIcon(glyph = TauncherGlyph.CHECK, tint = fg, size = 13.dp)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
