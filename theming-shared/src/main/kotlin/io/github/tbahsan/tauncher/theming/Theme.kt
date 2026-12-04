package io.github.tbahsan.tauncher.theming

import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import java.io.File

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

/** Maps FontChoice (+ optional app-private SAF font path) to a Compose FontFamily. */
fun launcherTypography(fontChoice: FontChoice, customFontPath: String? = null): Typography {
    val family = when (fontChoice) {
        FontChoice.SANS -> FontFamily.SansSerif
        FontChoice.SERIF -> FontFamily.Serif
        FontChoice.MONO -> FontFamily.Monospace
        FontChoice.CUSTOM -> {
            if (customFontPath.isNullOrBlank()) {
                FontFamily.SansSerif
            } else {
                runCatching {
                    val file = File(customFontPath)
                    if (file.exists() && file.canRead()) {
                        FontFamily(Typeface.createFromFile(file))
                    } else {
                        FontFamily.SansSerif
                    }
                }.getOrDefault(FontFamily.SansSerif)
            }
        }
    }
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
    )
}

/** Wraps MaterialTheme with Tauncher's active monochrome color scheme and typography. */
@Composable
fun LauncherTheme(settings: LauncherSettings, content: @Composable () -> Unit) {
    val typography = remember(settings.fontChoice, settings.customFontPath) {
        launcherTypography(settings.fontChoice, settings.customFontPath)
    }
    MaterialTheme(
        colorScheme = launcherColorScheme(settings),
        typography = typography,
        content = content,
    )
}
