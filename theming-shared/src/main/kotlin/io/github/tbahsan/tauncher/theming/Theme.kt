package io.github.tbahsan.tauncher.theming

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkMonochromeScheme = darkColorScheme(
    primary = DesignTokens.DarkInk,
    onPrimary = DesignTokens.DarkBackground,
    primaryContainer = DesignTokens.DarkSurfaceVariant,
    onPrimaryContainer = DesignTokens.DarkInk,
    secondary = DesignTokens.DarkInkSoft,
    onSecondary = DesignTokens.DarkBackground,
    background = DesignTokens.DarkBackground,
    onBackground = DesignTokens.DarkInk,
    surface = DesignTokens.DarkSurface,
    onSurface = DesignTokens.DarkInk,
    surfaceVariant = DesignTokens.DarkSurfaceVariant,
    onSurfaceVariant = DesignTokens.DarkInkSoft,
    outline = DesignTokens.DarkOutline,
    outlineVariant = DesignTokens.DarkSurfaceVariant,
    inverseSurface = DesignTokens.DarkInk,
    inverseOnSurface = DesignTokens.LightInk,
    inversePrimary = DesignTokens.LightInk,
)

private val LightMonochromeScheme = lightColorScheme(
    primary = DesignTokens.LightInk,
    onPrimary = DesignTokens.LightBackground,
    primaryContainer = DesignTokens.LightSurfaceVariant,
    onPrimaryContainer = DesignTokens.LightInk,
    secondary = DesignTokens.LightInkSoft,
    onSecondary = DesignTokens.LightBackground,
    background = DesignTokens.LightBackground,
    onBackground = DesignTokens.LightInk,
    surface = DesignTokens.LightSurface,
    onSurface = DesignTokens.LightInk,
    surfaceVariant = DesignTokens.LightSurfaceVariant,
    onSurfaceVariant = DesignTokens.LightInkSoft,
    outline = DesignTokens.LightOutline,
    outlineVariant = DesignTokens.LightSurfaceVariant,
    inverseSurface = DesignTokens.LightInk,
    inverseOnSurface = DesignTokens.LightBackground,
    inversePrimary = DesignTokens.DarkInk,
)

/**
 * Resolves System/Light/Dark into one of two neutral Material 3 schemes.
 * Wallpaper-derived dynamic color and accent tinting are intentionally absent.
 * Third-party adaptive icons are rendered directly and do not read this scheme.
 */
@Composable
fun launcherColorScheme(settings: LauncherSettings): ColorScheme {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    return if (dark) DarkMonochromeScheme else LightMonochromeScheme
}

/** Wraps MaterialTheme with Tauncher's active monochrome color scheme. */
@Composable
fun LauncherTheme(settings: LauncherSettings, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = launcherColorScheme(settings),
        content = content,
    )
}
