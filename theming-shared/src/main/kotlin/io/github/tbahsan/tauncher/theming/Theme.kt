package io.github.tbahsan.tauncher.theming

import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import java.io.File

private val DarkMonochromeScheme = darkColorScheme(
    primary = DesignTokens.DarkInk,
    onPrimary = DesignTokens.DarkBackground,
    primaryContainer = DesignTokens.DarkSurfaceElevated,
    onPrimaryContainer = DesignTokens.DarkInk,
    secondary = DesignTokens.DarkInkSoft,
    onSecondary = DesignTokens.DarkBackground,
    secondaryContainer = DesignTokens.DarkSurfaceVariant,
    onSecondaryContainer = DesignTokens.DarkInk,
    background = DesignTokens.DarkBackground,
    onBackground = DesignTokens.DarkInk,
    surface = DesignTokens.DarkSurface,
    onSurface = DesignTokens.DarkInk,
    surfaceVariant = DesignTokens.DarkSurfaceVariant,
    onSurfaceVariant = DesignTokens.DarkInkSoft,
    surfaceContainerLowest = DesignTokens.DarkBackground,
    surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = DesignTokens.DarkSurface,
    surfaceContainerHigh = DesignTokens.DarkSurfaceElevated,
    surfaceContainerHighest = Color(0xFF242422),
    outline = DesignTokens.DarkOutline,
    outlineVariant = DesignTokens.DarkOutlineVariant,
    scrim = Color(0xFF000000),
    inverseSurface = DesignTokens.DarkInk,
    inverseOnSurface = DesignTokens.LightInk,
    inversePrimary = DesignTokens.LightInk,
)

private val LightMonochromeScheme = lightColorScheme(
    primary = DesignTokens.LightInk,
    onPrimary = DesignTokens.LightBackground,
    primaryContainer = DesignTokens.LightSurfaceElevated,
    onPrimaryContainer = DesignTokens.LightInk,
    secondary = DesignTokens.LightInkSoft,
    onSecondary = DesignTokens.LightBackground,
    secondaryContainer = DesignTokens.LightSurfaceVariant,
    onSecondaryContainer = DesignTokens.LightInk,
    background = DesignTokens.LightBackground,
    onBackground = DesignTokens.LightInk,
    surface = DesignTokens.LightSurface,
    onSurface = DesignTokens.LightInk,
    surfaceVariant = DesignTokens.LightSurfaceVariant,
    onSurfaceVariant = DesignTokens.LightInkSoft,
    surfaceContainerLowest = DesignTokens.LightSurface,
    surfaceContainerLow = Color(0xFFF5F4F0),
    surfaceContainer = DesignTokens.LightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFEAE9E4),
    surfaceContainerHighest = Color(0xFFE2E1DC),
    outline = DesignTokens.LightOutline,
    outlineVariant = DesignTokens.LightOutlineVariant,
    scrim = Color(0xFF000000),
    inverseSurface = DesignTokens.LightInk,
    inverseOnSurface = DesignTokens.LightBackground,
    inversePrimary = DesignTokens.DarkInk,
)

/**
 * Resolves System/Light/Dark into a color scheme.
 * Default is Tauncher's monochrome identity. Material You dynamic colors are
 * opt-in only (off by default) and keep the same neutral surfaces when used.
 */
@Composable
fun launcherColorScheme(settings: LauncherSettings): ColorScheme {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    if (settings.materialYouEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val base = if (dark) DarkMonochromeScheme else LightMonochromeScheme
        return dynamic.copy(
            background = base.background,
            onBackground = base.onBackground,
            surface = base.surface,
            onSurface = base.onSurface,
            surfaceVariant = base.surfaceVariant,
            onSurfaceVariant = base.onSurfaceVariant,
            surfaceContainerLowest = base.surfaceContainerLowest,
            surfaceContainerLow = base.surfaceContainerLow,
            surfaceContainer = base.surfaceContainer,
            surfaceContainerHigh = base.surfaceContainerHigh,
            surfaceContainerHighest = base.surfaceContainerHighest,
            outline = base.outline,
            outlineVariant = base.outlineVariant,
            scrim = base.scrim,
        )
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
