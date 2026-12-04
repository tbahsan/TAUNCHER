package io.github.tbahsan.tauncher.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.WallpaperSource

/**
 * The settings sheet — long-press the home screen to open it.
 *
 * Every control writes straight through to DataStore via [onSave]; the
 * settings flow then recomposes the whole UI, so this sheet can never drift
 * from what is rendered (the same single-source-of-truth rule as
 * LauncherSettings itself).
 *
 * Chip labels come from string resources (row-29 string hygiene — the
 * enums' own `label` fields are developer-facing only).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    iconPacks: List<InstalledIconPack>,
    onDismiss: () -> Unit,
    onSave: (LauncherSettings) -> Unit,
    onPickWallpaper: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            Section(stringResource(R.string.settings_theme)) {
                ChipRow {
                    for (mode in ThemeMode.entries) {
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSave(settings.copy(themeMode = mode)) },
                            label = { Text(stringResource(mode.labelRes())) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_calendar)) {
                ChipRow {
                    for (system in CalendarSystem.entries) {
                        FilterChip(
                            selected = settings.calendarSystem == system,
                            onClick = { onSave(settings.copy(calendarSystem = system)) },
                            label = { Text(stringResource(system.labelRes())) },
                        )
                    }
                }
            }

            // Icon packs: offered only when at least one pack is installed —
            // an "Original"-only list would just be noise.
            if (iconPacks.isNotEmpty()) {
                Section(stringResource(R.string.settings_icon_pack)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = settings.iconPackPackage == null,
                            onClick = { onSave(settings.copy(iconPackPackage = null)) },
                            label = { Text(stringResource(R.string.icon_pack_original)) },
                        )
                        for (pack in iconPacks) {
                            FilterChip(
                                selected = settings.iconPackPackage == pack.packageName,
                                onClick = { onSave(settings.copy(iconPackPackage = pack.packageName)) },
                                label = { Text(pack.label) },
                            )
                        }
                    }
                }
            }

            Section(stringResource(R.string.settings_home_grid)) {
                Stepper(
                    value = settings.gridColumns,
                    range = 3..6,
                    onChange = { onSave(settings.copy(gridColumns = it)) },
                )
            }

            Section(stringResource(R.string.settings_drawer_grid)) {
                Stepper(
                    value = settings.drawerGridColumns,
                    range = 4..7,
                    onChange = { onSave(settings.copy(drawerGridColumns = it)) },
                )
            }

            SwitchRow(
                title = stringResource(R.string.settings_labels),
                checked = settings.showLabels,
                onChange = { onSave(settings.copy(showLabels = it)) },
            )

            SwitchRow(
                title = stringResource(R.string.settings_girih),
                checked = settings.geometryEnabled,
                onChange = { onSave(settings.copy(geometryEnabled = it)) },
            )

            SwitchRow(
                title = stringResource(R.string.settings_status_strip),
                checked = settings.showStatusStrip,
                onChange = { onSave(settings.copy(showStatusStrip = it)) },
            )

            Section(stringResource(R.string.settings_wallpaper)) {
                ChipRow {
                    FilterChip(
                        selected = settings.wallpaperSource == WallpaperSource.BUNDLED_GIRIH,
                        onClick = { onSave(settings.copy(wallpaperSource = WallpaperSource.BUNDLED_GIRIH)) },
                        label = { Text(stringResource(R.string.wallpaper_bundled)) },
                    )
                    FilterChip(
                        selected = settings.wallpaperSource == WallpaperSource.USER_PHOTO,
                        // Picking a photo persists it through the activity's
                        // Photo Picker result; selecting the chip alone only
                        // marks the intent.
                        onClick = onPickWallpaper,
                        label = { Text(stringResource(R.string.wallpaper_photo)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** − / + stepper. The glyphs are mathematical symbols, not translatable strings. */
@Composable
private fun Stepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        StepButton(glyph = "−", enabled = value > range.first, onClick = { onChange(value - 1) })
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.Center,
        )
        StepButton(glyph = "+", enabled = value < range.last, onClick = { onChange(value + 1) })
    }
}

@Composable
private fun StepButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.outline
            },
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// Enum → string resource. The mapping lives in code; the user-facing text
// lives in resources (row-29 string hygiene).
@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@StringRes
private fun CalendarSystem.labelRes(): Int = when (this) {
    CalendarSystem.GREGORIAN -> R.string.calendar_gregorian
    CalendarSystem.HIJRI -> R.string.calendar_hijri
    CalendarSystem.BANGLA -> R.string.calendar_bangla
}