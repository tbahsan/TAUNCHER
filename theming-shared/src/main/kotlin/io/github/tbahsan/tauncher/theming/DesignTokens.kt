package io.github.tbahsan.tauncher.theming

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Monochrome Geometry v4 — visual tokens mirrored from design/preview.html.
 * These values style Tauncher's own chrome only, never third-party app icons.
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

    val WidgetCorner = 24.dp
    val SmallWidgetCorner = 18.dp
    val DockCorner = 26.dp
    val IconCorner = 13.dp

    /**
     * Tile background for the drawer icon placeholder (see AppDrawerSheet's
     * AppIcon). Achromatic and quiet — icon artwork is the icon pack layer's
     * job (PROJECT.md decision 2026-12-04: icons keep original colors, and
     * opt-in packs may redraw artwork).
     */
    val tileBackground = DarkSurfaceVariant
}
