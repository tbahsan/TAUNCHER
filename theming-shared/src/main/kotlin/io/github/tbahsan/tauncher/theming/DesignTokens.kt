package io.github.tbahsan.tauncher.theming

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Monochrome Geometry v6 — visual tokens mirrored from design/preview.html
 * and refined for premium frosted glass, hairline borders, and Sketch ink contrast.
 * These values style Tauncher's own chrome only, never third-party app icons
 * unless an opt-in icon style is active.
 */
object DesignTokens {
    // Dark: premium OLED-leaning neutrals with clear elevation tiers.
    val DarkBackground = Color(0xFF000000)
    val DarkSurface = Color(0xFF121212)
    val DarkSurfaceElevated = Color(0xFF1A1A1A)
    val DarkSurfaceVariant = Color(0xFF1E1E1E)
    val DarkInk = Color(0xFFF5F5F2)
    val DarkInkSoft = Color(0xFFD2D2CD)
    val DarkOutline = Color(0xFF6A6A66)
    val DarkOutlineVariant = Color(0xFF2C2C2A)

    // Light: editorial bone/paper neutrals with soft contrast.
    val LightBackground = Color(0xFFF8F7F3)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFF1F0EC)
    val LightSurfaceVariant = Color(0xFFEAE9E4)
    val LightInk = Color(0xFF111111)
    val LightInkSoft = Color(0xFF3A3A37)
    val LightOutline = Color(0xFF8A8A84)
    val LightOutlineVariant = Color(0xFFD7D6D1)

    /** Geometry is intentionally quieter than text and interactive controls. */
    const val GeometryOpacity = 0.06f

    /** Frosted glass surface opacity over live blurred home content. */
    const val FrostedSurfaceAlpha = 0.82f
    const val StudioSurfaceAlpha = 0.88f
    const val HairlineAlpha = 0.18f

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
