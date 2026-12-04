package io.github.tbahsan.tauncher.theming

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * The girih lattice — the mathematical-craft layer of the visual identity.
 *
 * One drawing function, two jobs (wallpaper decision 2026-12-04):
 *  - **Layer 0**: the bundled wallpaper IS this lattice on the background
 *    colour — procedural, so there are no bitmap assets to ship and builds
 *    stay reproducible;
 *  - **Layer 2**: the same lattice again at ~6% opacity as an overlay on top
 *    of any wallpaper (including the user's own photo), opt-out via settings.
 *
 * The motif is an eight-point star: two squares sharing a centre, one
 * rotated 45°. Alternate rows are offset by half a step so the lattice
 * breathes instead of gridding. It is geometry, not ornament — every line
 * follows from the square-and-diamond construction.
 */
@Composable
fun GirihLayer(
    modifier: Modifier = Modifier,
    ink: Color,
    alpha: Float,
    starRadius: Dp = 38.dp,
    spacing: Dp = 96.dp,
    strokeWidth: Dp = 1.25.dp,
) {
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
                drawPath(squarePath(centre, radius, rotated = false), ink, alpha = alpha, style = stroke)
                drawPath(squarePath(centre, radius, rotated = true), ink, alpha = alpha, style = stroke)
                x += gap
            }
            y += gap
            row++
        }
    }
}

/** One square of the eight-point star; `rotated` turns it into the diamond. */
private fun squarePath(centre: Offset, radius: Float, rotated: Boolean): Path {
    val path = Path()
    val startDeg = if (rotated) 90.0 else 45.0
    for (corner in 0..3) {
        val angle = Math.toRadians(startDeg + 90.0 * corner)
        val point = Offset(
            x = (centre.x + radius * cos(angle)).toFloat(),
            y = (centre.y + radius * sin(angle)).toFloat(),
        )
        if (corner == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    return path
}