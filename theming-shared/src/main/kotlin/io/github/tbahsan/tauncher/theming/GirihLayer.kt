package io.github.tbahsan.tauncher.theming

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * The girih geometry layer — the mathematical-craft visual identity
 * (PROJECT.md §2 row 15, §11).
 *
 * One drawing function, four procedural vector patterns (no bitmap assets,
 * reproducible builds, zero animation):
 *  - [GirihPattern.LATTICE] — classic eight-point star (two offset squares)
 *  - [GirihPattern.ZELLIJ]  — interlocking octagons and cross tiles
 *  - [GirihPattern.KHATAM]  — radiating eight-fold geometric rosette
 *  - [GirihPattern.MIHRAB]  — repeating pointed-arch proportion grid
 */
@Composable
fun GirihLayer(
    modifier: Modifier = Modifier,
    ink: Color,
    alpha: Float,
    pattern: GirihPattern = GirihPattern.LATTICE,
    starRadius: Dp = 38.dp,
    spacing: Dp = 96.dp,
    strokeWidth: Dp = 1.25.dp,
) {
    if (alpha <= 0f) return

    Canvas(modifier = modifier) {
        val radius = starRadius.toPx()
        val gap = spacing.toPx()
        val stroke = Stroke(width = strokeWidth.toPx())

        var row = 0
        var y = 0f
        while (y <= size.height + radius) {
            var x = if (row % 2 == 1) gap / 2 else 0f
            while (x <= size.width + radius) {
                val centre = Offset(x, y)
                when (pattern) {
                    GirihPattern.LATTICE -> drawLattice(centre, radius, ink, alpha, stroke)
                    GirihPattern.ZELLIJ -> drawZellij(centre, radius, ink, alpha, stroke)
                    GirihPattern.KHATAM -> drawKhatam(centre, radius, ink, alpha, stroke)
                    GirihPattern.MIHRAB -> drawMihrab(centre, radius, ink, alpha, stroke)
                }
                x += gap
            }
            y += gap
            row++
        }
    }
}

private fun DrawScope.drawLattice(
    centre: Offset,
    radius: Float,
    ink: Color,
    alpha: Float,
    stroke: Stroke,
) {
    drawPath(regularPolygon(centre, radius, sides = 4, startDeg = 45.0), ink, alpha = alpha, style = stroke)
    drawPath(regularPolygon(centre, radius, sides = 4, startDeg = 90.0), ink, alpha = alpha, style = stroke)
}

private fun DrawScope.drawZellij(
    centre: Offset,
    radius: Float,
    ink: Color,
    alpha: Float,
    stroke: Stroke,
) {
    // Outer octagon + inner cross-star.
    drawPath(regularPolygon(centre, radius, sides = 8, startDeg = 22.5), ink, alpha = alpha, style = stroke)
    drawPath(regularPolygon(centre, radius * 0.56f, sides = 4, startDeg = 0.0), ink, alpha = alpha, style = stroke)
    drawCircle(color = ink, radius = radius * 0.16f, center = centre, alpha = alpha, style = stroke)
}

private fun DrawScope.drawKhatam(
    centre: Offset,
    radius: Float,
    ink: Color,
    alpha: Float,
    stroke: Stroke,
) {
    // 8-pointed star polygon + inscribed octagon + radiating spokes.
    val star = Path()
    val inner = radius * 0.48f
    for (i in 0 until 16) {
        val r = if (i % 2 == 0) radius else inner
        val angle = Math.toRadians(i * 22.5)
        val pt = Offset(centre.x + (r * cos(angle)).toFloat(), centre.y + (r * sin(angle)).toFloat())
        if (i == 0) star.moveTo(pt.x, pt.y) else star.lineTo(pt.x, pt.y)
    }
    star.close()
    drawPath(star, ink, alpha = alpha, style = stroke)
    drawPath(regularPolygon(centre, inner, sides = 8, startDeg = 22.5), ink, alpha = alpha, style = stroke)
}

private fun DrawScope.drawMihrab(
    centre: Offset,
    radius: Float,
    ink: Color,
    alpha: Float,
    stroke: Stroke,
) {
    // Pointed arch silhouette constructed from two symmetric quadratic curves.
    val halfW = radius * 0.72f
    val top = centre.y - radius
    val shoulderY = centre.y - radius * 0.15f
    val bottom = centre.y + radius * 0.85f
    val arch = Path().apply {
        moveTo(centre.x - halfW, bottom)
        lineTo(centre.x - halfW, shoulderY)
        quadraticTo(centre.x - halfW, top + radius * 0.35f, centre.x, top)
        quadraticTo(centre.x + halfW, top + radius * 0.35f, centre.x + halfW, shoulderY)
        lineTo(centre.x + halfW, bottom)
        close()
    }
    drawPath(arch, ink, alpha = alpha, style = stroke)
    // Inner structural key-diamond.
    drawPath(regularPolygon(Offset(centre.x, centre.y + radius * 0.15f), radius * 0.28f, 4, 0.0), ink, alpha = alpha, style = stroke)
}

private fun regularPolygon(centre: Offset, radius: Float, sides: Int, startDeg: Double): Path {
    val path = Path()
    val step = 360.0 / sides
    for (i in 0 until sides) {
        val angle = Math.toRadians(startDeg + step * i)
        val point = Offset(
            x = (centre.x + radius * cos(angle)).toFloat(),
            y = (centre.y + radius * sin(angle)).toFloat(),
        )
        if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    return path
}
