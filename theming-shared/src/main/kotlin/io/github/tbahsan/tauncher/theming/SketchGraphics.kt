package io.github.tbahsan.tauncher.theming

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-inked architectural Sketch drawing helpers (PROJECT.md §2 row 21, §11).
 *
 * Distinct from Crisp: renders double-ink outlines with deterministic micro-jitter,
 * corner drafting ticks, and subtle cross-hatch accents without relying on
 * external bitmap textures or heavy blur shaders.
 */
object SketchGraphics {

    fun DrawScope.drawSketchRoundedFrame(
        color: Color,
        cornerRadiusPx: Float,
        alpha: Float = 0.72f,
    ) {
        val inset = 2.dp.toPx()
        val w = size.width - inset * 2f
        val h = size.height - inset * 2f
        if (w <= 8f || h <= 8f) return

        // Primary ink stroke
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(inset, inset),
            size = Size(w, h),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        // Secondary offset hand-inked pass
        drawRoundRect(
            color = color.copy(alpha = alpha * 0.42f),
            topLeft = Offset(inset + 1.4.dp.toPx(), inset + 1.1.dp.toPx()),
            size = Size((w - 1.8.dp.toPx()).coerceAtLeast(1f), (h - 1.6.dp.toPx()).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((cornerRadiusPx - 1.dp.toPx()).coerceAtLeast(2f)),
            style = Stroke(
                width = 0.85.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 6f), 2f),
            ),
        )
        // Drafting corner hatch ticks (top-left & bottom-right)
        val tick = 9.dp.toPx()
        val hatchColor = color.copy(alpha = alpha * 0.55f)
        val hatchStroke = 1.dp.toPx()
        for (i in 0..2) {
            val offset = i * 4.dp.toPx()
            drawLine(
                color = hatchColor,
                start = Offset(inset + 6.dp.toPx() + offset, inset + tick),
                end = Offset(inset + tick + offset, inset + 4.dp.toPx()),
                strokeWidth = hatchStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = hatchColor,
                start = Offset(size.width - inset - tick - offset, size.height - inset - 4.dp.toPx()),
                end = Offset(size.width - inset - 6.dp.toPx() - offset, size.height - inset - tick),
                strokeWidth = hatchStroke,
                cap = StrokeCap.Round,
            )
        }
    }

    fun DrawScope.drawSketchCircle(
        color: Color,
        center: Offset,
        radius: Float,
        strokePx: Float = 1.5.dp.toPx(),
    ) {
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val angle = 2.0 * PI * i / steps
            val wobble = (sin(angle * 5.0) * 0.9f + cos(angle * 3.0) * 0.6f)
            val r = radius + wobble
            val x = center.x + (r * cos(angle)).toFloat()
            val y = center.y + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color, style = Stroke(width = strokePx))
        drawCircle(
            color = color.copy(alpha = 0.4f),
            radius = (radius - 1.6.dp.toPx()).coerceAtLeast(1f),
            center = Offset(center.x + 0.9f, center.y + 0.7f),
            style = Stroke(width = strokePx * 0.55f),
        )
    }

    fun DrawScope.drawSketchLine(
        color: Color,
        start: Offset,
        end: Offset,
        strokePx: Float = 1.5.dp.toPx(),
    ) {
        val mid = Offset((start.x + end.x) / 2f + 0.7f, (start.y + end.y) / 2f - 0.6f)
        val p = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(mid.x, mid.y, end.x, end.y)
        }
        drawPath(p, color = color, style = Stroke(width = strokePx, cap = StrokeCap.Round))
        drawLine(
            color = color.copy(alpha = 0.35f),
            start = Offset(start.x + 0.7f, start.y + 0.7f),
            end = Offset(end.x + 0.7f, end.y + 0.7f),
            strokeWidth = strokePx * 0.55f,
            cap = StrokeCap.Round,
        )
    }
}
