package io.github.tbahsan.tauncher.theming

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Icon silhouette masks (PROJECT.md §11 color contract).
 *
 * Masks clip the silhouette ONLY — they never recolor, tint, or apply a
 * colored backplate to third-party app icons.
 */
object IconShapes {

    /** Superellipse (n = 4) continuous squircle. */
    val Squircle: Shape = GenericShape { size, _ ->
        val w = size.width / 2f
        val h = size.height / 2f
        val steps = 64
        val exp = 0.5 // 2 / n with n = 4
        for (i in 0..steps) {
            val theta = 2.0 * PI * i / steps
            val c = cos(theta)
            val s = sin(theta)
            val x = w + (w * sign(c) * abs(c).pow(exp)).toFloat()
            val y = h + (h * sign(s) * abs(s).pow(exp)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** Rounded square using DesignTokens.IconCorner (13 dp). */
    val RoundedSquare: Shape = RoundedCornerShape(DesignTokens.IconCorner)

    /** Teardrop: three rounded corners + one crisp bottom-right corner. */
    val Teardrop: Shape = RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 12,
    )

    /** Resolve user's IconShape preference to a Compose clip Shape. */
    fun forSetting(shape: IconShape): Shape = when (shape) {
        IconShape.Adaptive -> RectangleShape
        IconShape.Circle -> CircleShape
        IconShape.Squircle -> Squircle
        IconShape.RoundedSquare -> RoundedSquare
        IconShape.Teardrop -> Teardrop
    }
}
