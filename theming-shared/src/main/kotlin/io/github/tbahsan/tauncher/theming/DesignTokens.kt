package io.github.tbahsan.tauncher.theming

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Monochrome Geometry v5 — visual tokens mirrored from design/preview.html
 * and refined for frosted glass, hairline borders, and Sketch ink contrast.
 * These values style Tauncher's own chrome only, never third-party app icons
 * unless an opt-in icon style is active.
 */
object DesignTokens {
    val DarkBackground = Color(0xFF090909)
    val DarkSurface = Color(0xFF151515)
    val DarkSurfaceVariant = Color(0xFF1D1D1D)
    val DarkInk = Color(0xFFF5F5F2)
    val DarkInkSoft = Color(0xFFD4D4CF)
    val DarkOutline = Color(0xFF62625F)

    val LightBackground = Color(0xFFF5F5F1)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFEAEAE5)
    val LightInk = Color(0xFF111111)
    val LightInkSoft = Color(0xFF333330)
    val LightOutline = Color(0xFF999992)

    /** Geometry is intentionally quieter than text and interactive controls. */
    const val GeometryOpacity = 0.06f

    /** Frosted glass surface opacity over live blurred home content. */
    const val FrostedSurfaceAlpha = 0.78f
    const val StudioSurfaceAlpha = 0.86f
    const val HairlineAlpha = 0.24f

    val WidgetCorner = 24.dp
    val SmallWidgetCorner = 18.dp
    val DockCorner = 26.dp
    val IconCorner = 13.dp
    val PopoverCorner = 20.dp

    /**
     * Tile background for icon plates and placeholders.
     */
    val tileBackground = DarkSurfaceVariant
}
