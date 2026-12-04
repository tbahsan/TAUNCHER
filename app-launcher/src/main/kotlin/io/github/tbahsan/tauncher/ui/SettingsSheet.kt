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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.service.NotificationBadgeStore
import io.github.tbahsan.tauncher.service.TauncherLockService
import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.FontChoice
import io.github.tbahsan.tauncher.theming.GirihPattern
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconSize
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.PrayerMethod
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetSkin
import io.github.tbahsan.tauncher.theming.calendar.PrayerSolarEngine

/**
 * Full Monochrome Geometry customization studio — long-press empty home space
 * to open. Every control writes atomically through [onSave] to DataStore.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    layout: HomeLayout,
    iconPacks: List<InstalledIconPack>,
    homeCustom: Boolean,
    hasHiddenPin: Boolean,
    hasCrashLog: Boolean,
    onDismiss: () -> Unit,
    onSave: (LauncherSettings) -> Unit,
    onPickWallpaper: () -> Unit,
    onPickCustomFont: () -> Unit,
    onToggleStackWidget: (String) -> Unit,
    onAddSystemWidget: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onAddQsTile: () -> Unit,
    onAddCcTile: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSetHiddenPin: (String?) -> Unit,
    onCopyCrash: () -> Unit,
    onResetHome: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var prayerSectionExpanded by remember { mutableStateOf(settings.prayerTimesEnabled) }
    var showPinDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "0.3.0"
    }
    val lockServiceEnabled = remember(settings.doubleTapAction, context) {
        TauncherLockService.isEnabled(context)
    }
    val notifAccessEnabled = remember(settings.notificationBadgesEnabled, context) {
        NotificationBadgeStore.isListenerEnabled(context)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            // --- Appearance ---
            Section(stringResource(R.string.settings_theme)) {
                ChipWrap {
                    for (mode in ThemeMode.entries) {
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSave(settings.copy(themeMode = mode)) },
                            label = { Text(stringResource(mode.labelRes())) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_clock_style)) {
                ChipWrap {
                    for (style in ClockStyle.entries) {
                        FilterChip(
                            selected = settings.clockStyle == style,
                            onClick = { onSave(settings.copy(clockStyle = style)) },
                            label = { Text(stringResource(style.labelRes())) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_clock_format)) {
                ChipWrap {
                    for (fmt in ClockTimeFormat.entries) {
                        FilterChip(
                            selected = settings.clockTimeFormat == fmt,
                            onClick = { onSave(settings.copy(clockTimeFormat = fmt)) },
                            label = { Text(stringResource(fmt.labelRes())) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_font)) {
                ChipWrap {
                    for (font in FontChoice.entries) {
                        FilterChip(
                            selected = settings.fontChoice == font,
                            onClick = {
                                if (font == FontChoice.CUSTOM) {
                                    onPickCustomFont()
                                } else {
                                    onSave(settings.copy(fontChoice = font))
                                }
                            },
                            label = { Text(stringResource(font.labelRes())) },
                        )
                    }
                }
            }

            // --- Widgets & Stack ---
            HorizontalDivider()

            Section(stringResource(R.string.settings_widgets_title)) {
                SwitchRow(
                    title = stringResource(R.string.settings_show_widgets),
                    checked = settings.showWidgets,
                    onChange = { onSave(settings.copy(showWidgets = it)) },
                )
            }

            if (settings.showWidgets) {
                Section(stringResource(R.string.settings_analog_style)) {
                    ChipWrap {
                        for (style in AnalogClockStyle.entries) {
                            FilterChip(
                                selected = settings.analogClockStyle == style,
                                onClick = { onSave(settings.copy(analogClockStyle = style)) },
                                label = { Text(stringResource(style.labelRes())) },
                            )
                        }
                    }
                }

                Section(stringResource(R.string.settings_widget_skin)) {
                    ChipWrap {
                        for (skin in WidgetSkin.entries) {
                            FilterChip(
                                selected = settings.widgetSkin == skin,
                                onClick = { onSave(settings.copy(widgetSkin = skin)) },
                                label = { Text(stringResource(skin.labelRes())) },
                            )
                        }
                    }
                }

                Section(stringResource(R.string.settings_widget_bg)) {
                    ChipWrap {
                        for (bg in WidgetBackground.entries) {
                            FilterChip(
                                selected = settings.widgetBackground == bg,
                                onClick = { onSave(settings.copy(widgetBackground = bg)) },
                                label = { Text(stringResource(bg.labelRes())) },
                            )
                        }
                    }
                }

                Section(stringResource(R.string.settings_widget_stack)) {
                    ChipWrap {
                        for (kind in BuiltInWidgetKind.entries) {
                            FilterChip(
                                selected = kind.name in layout.widgetStack,
                                onClick = { onToggleStackWidget(kind.name) },
                                label = { Text(stringResource(kind.labelRes())) },
                            )
                        }
                    }
                }
            }

            OutlinedButton(onClick = onAddSystemWidget) {
                Text(stringResource(R.string.widget_add_system))
            }

            // --- Wallpaper & Girih ---
            HorizontalDivider()

            Section(stringResource(R.string.settings_wallpaper)) {
                ChipWrap {
                    FilterChip(
                        selected = settings.wallpaperSource == WallpaperSource.BUNDLED_GIRIH,
                        onClick = { onSave(settings.copy(wallpaperSource = WallpaperSource.BUNDLED_GIRIH)) },
                        label = { Text(stringResource(R.string.wallpaper_bundled)) },
                    )
                    FilterChip(
                        selected = settings.wallpaperSource == WallpaperSource.USER_PHOTO,
                        onClick = onPickWallpaper,
                        label = { Text(stringResource(R.string.wallpaper_photo)) },
                    )
                }
            }

            SwitchRow(
                title = stringResource(R.string.settings_girih),
                checked = settings.geometryEnabled,
                onChange = { onSave(settings.copy(geometryEnabled = it)) },
            )

            if (settings.geometryEnabled || settings.wallpaperSource == WallpaperSource.BUNDLED_GIRIH) {
                Section(stringResource(R.string.settings_girih_pattern)) {
                    ChipWrap {
                        for (pattern in GirihPattern.entries) {
                            FilterChip(
                                selected = settings.girihPattern == pattern,
                                onClick = { onSave(settings.copy(girihPattern = pattern)) },
                                label = { Text(stringResource(pattern.labelRes())) },
                            )
                        }
                    }
                }
                if (settings.geometryEnabled) {
                    Section(stringResource(R.string.settings_girih_weight)) {
                        ChipWrap {
                            for (weight in GirihWeight.entries) {
                                FilterChip(
                                    selected = settings.girihWeight == weight,
                                    onClick = { onSave(settings.copy(girihWeight = weight)) },
                                    label = { Text(stringResource(weight.labelRes())) },
                                )
                            }
                        }
                    }
                }
            }

            // --- Icons & Density ---
            HorizontalDivider()

            if (iconPacks.isNotEmpty()) {
                Section(stringResource(R.string.settings_icon_pack)) {
                    ChipWrap {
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

            Section(stringResource(R.string.settings_icon_shape)) {
                ChipWrap {
                    for (shape in IconShape.entries) {
                        FilterChip(
                            selected = settings.iconShape == shape,
                            onClick = { onSave(settings.copy(iconShape = shape)) },
                            label = { Text(stringResource(shape.labelRes())) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_icon_size)) {
                ChipWrap {
                    for (size in IconSize.entries) {
                        FilterChip(
                            selected = settings.iconSize == size,
                            onClick = { onSave(settings.copy(iconSize = size)) },
                            label = { Text(stringResource(size.labelRes())) },
                        )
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

            Section(stringResource(R.string.settings_dock_size)) {
                Stepper(
                    value = settings.dockSize,
                    range = 3..5,
                    onChange = { onSave(settings.copy(dockSize = it)) },
                )
            }

            SwitchRow(
                title = stringResource(R.string.settings_labels),
                checked = settings.showLabels,
                onChange = { onSave(settings.copy(showLabels = it)) },
            )

            SwitchRow(
                title = stringResource(R.string.settings_status_strip),
                checked = settings.showStatusStrip,
                onChange = { onSave(settings.copy(showStatusStrip = it)) },
            )

            SwitchRow(
                title = stringResource(R.string.settings_drawer_index_rail),
                checked = settings.showDrawerIndexRail,
                onChange = { onSave(settings.copy(showDrawerIndexRail = it)) },
            )

            SwitchRow(
                title = stringResource(R.string.settings_drawer_autofocus),
                checked = settings.drawerAutoFocusSearch,
                onChange = { onSave(settings.copy(drawerAutoFocusSearch = it)) },
            )

            // --- Gestures & Opt-In Badges ---
            HorizontalDivider()

            Section(stringResource(R.string.settings_double_tap)) {
                ChipWrap {
                    for (action in DoubleTapAction.entries) {
                        FilterChip(
                            selected = settings.doubleTapAction == action,
                            onClick = { onSave(settings.copy(doubleTapAction = action)) },
                            label = { Text(stringResource(action.labelRes())) },
                        )
                    }
                }
                if (settings.doubleTapAction == DoubleTapAction.LOCK_SCREEN && !lockServiceEnabled) {
                    Text(
                        text = stringResource(R.string.settings_lock_service_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onOpenAccessibilitySettings) {
                        Text(stringResource(R.string.settings_enable_lock_service))
                    }
                }
            }

            SwitchRow(
                title = stringResource(R.string.settings_notification_badges),
                checked = settings.notificationBadgesEnabled,
                onChange = { onSave(settings.copy(notificationBadgesEnabled = it)) },
            )
            if (settings.notificationBadgesEnabled && !notifAccessEnabled) {
                Text(
                    text = stringResource(R.string.settings_notification_access_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onOpenNotificationAccess) {
                    Text(stringResource(R.string.settings_grant_notification_access))
                }
            }

            // --- Calendar & Opt-In Prayer (collapsed by default per §2 row 13) ---
            HorizontalDivider()

            Section(stringResource(R.string.settings_calendar)) {
                ChipWrap {
                    for (system in CalendarSystem.entries) {
                        FilterChip(
                            selected = settings.calendarSystem == system,
                            onClick = { onSave(settings.copy(calendarSystem = system)) },
                            label = { Text(stringResource(system.labelRes())) },
                        )
                    }
                }
            }

            SwitchRow(
                title = stringResource(R.string.settings_triple_calendar),
                checked = settings.tripleCalendarStrip,
                onChange = { onSave(settings.copy(tripleCalendarStrip = it)) },
            )

            TextButton(onClick = { prayerSectionExpanded = !prayerSectionExpanded }) {
                Text(
                    stringResource(
                        if (prayerSectionExpanded) R.string.settings_prayer_hide else R.string.settings_prayer_show,
                    ),
                )
            }
            if (prayerSectionExpanded) {
                SwitchRow(
                    title = stringResource(R.string.settings_prayer_enable),
                    checked = settings.prayerTimesEnabled,
                    onChange = { onSave(settings.copy(prayerTimesEnabled = it)) },
                )
                if (settings.prayerTimesEnabled) {
                    Section(stringResource(R.string.settings_prayer_city)) {
                        ChipWrap {
                            for (city in PrayerSolarEngine.BUNDLED_CITIES) {
                                FilterChip(
                                    selected = settings.prayerCityId == city.id,
                                    onClick = { onSave(settings.copy(prayerCityId = city.id)) },
                                    label = { Text(city.name) },
                                )
                            }
                        }
                    }
                    Section(stringResource(R.string.settings_prayer_method)) {
                        ChipWrap {
                            for (method in PrayerMethod.entries) {
                                FilterChip(
                                    selected = settings.prayerMethod == method,
                                    onClick = { onSave(settings.copy(prayerMethod = method)) },
                                    label = { Text(method.label) },
                                )
                            }
                        }
                    }
                    SwitchRow(
                        title = stringResource(R.string.settings_hanafi_asr),
                        checked = settings.hanafiAsr,
                        onChange = { onSave(settings.copy(hanafiAsr = it)) },
                    )
                }
            }

            // --- Motion, Privacy, Quick Settings & SAF Backup ---
            HorizontalDivider()

            Section(stringResource(R.string.settings_motion)) {
                ChipWrap {
                    val speeds = listOf(
                        0f to R.string.motion_off,
                        0.5f to R.string.motion_slow,
                        1.0f to R.string.motion_normal,
                        1.5f to R.string.motion_fast,
                        2.0f to R.string.motion_snappy,
                    )
                    for ((scale, labelId) in speeds) {
                        FilterChip(
                            selected = settings.motionScale == scale,
                            onClick = { onSave(settings.copy(motionScale = scale)) },
                            label = { Text(stringResource(labelId)) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_backup_title)) {
                Text(
                    text = stringResource(R.string.settings_backup_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ChipWrap {
                    OutlinedButton(onClick = onExportBackup) {
                        Text(stringResource(R.string.backup_export))
                    }
                    OutlinedButton(onClick = onImportBackup) {
                        Text(stringResource(R.string.backup_import))
                    }
                }
            }

            Section(stringResource(R.string.settings_tools_title)) {
                ChipWrap {
                    OutlinedButton(onClick = onAddQsTile) {
                        Text(stringResource(R.string.settings_add_qs_tile))
                    }
                    OutlinedButton(onClick = onAddCcTile) {
                        Text(stringResource(R.string.settings_add_cc_tile))
                    }
                    OutlinedButton(onClick = {
                        newPin = ""
                        showPinDialog = true
                    }) {
                        Text(
                            stringResource(
                                if (hasHiddenPin) R.string.settings_change_pin else R.string.settings_set_pin,
                            ),
                        )
                    }
                    if (hasCrashLog) {
                        OutlinedButton(onClick = onCopyCrash) {
                            Text(stringResource(R.string.settings_copy_crash))
                        }
                    }
                }
            }

            if (homeCustom) {
                TextButton(onClick = onResetHome) {
                    Text(stringResource(R.string.reset_home_layout))
                }
            }

            HorizontalDivider()

            Section(stringResource(R.string.settings_about_title)) {
                Text(
                    text = stringResource(R.string.settings_about_version, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.settings_about_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(stringResource(R.string.settings_pin_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.hidden_pin_honesty_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(R.string.hidden_pin_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPin.length >= 4,
                    onClick = {
                        onSetHiddenPin(newPin)
                        showPinDialog = false
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                Row {
                    if (hasHiddenPin) {
                        TextButton(onClick = {
                            onSetHiddenPin(null)
                            showPinDialog = false
                        }) {
                            Text(stringResource(R.string.clear_pin))
                        }
                    }
                    TextButton(onClick = { showPinDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipWrap(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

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

@StringRes
private fun GirihPattern.labelRes(): Int = when (this) {
    GirihPattern.LATTICE -> R.string.girih_lattice
    GirihPattern.ZELLIJ -> R.string.girih_zellij
    GirihPattern.KHATAM -> R.string.girih_khatam
    GirihPattern.MIHRAB -> R.string.girih_mihrab
}

@StringRes
private fun GirihWeight.labelRes(): Int = when (this) {
    GirihWeight.OFF -> R.string.girih_weight_off
    GirihWeight.SUBTLE -> R.string.girih_weight_subtle
    GirihWeight.BOLD -> R.string.girih_weight_bold
}

@StringRes
private fun IconShape.labelRes(): Int = when (this) {
    IconShape.Adaptive -> R.string.shape_adaptive
    IconShape.Circle -> R.string.shape_circle
    IconShape.Squircle -> R.string.shape_squircle
    IconShape.RoundedSquare -> R.string.shape_rounded
    IconShape.Teardrop -> R.string.shape_teardrop
}

@StringRes
private fun IconSize.labelRes(): Int = when (this) {
    IconSize.SMALL -> R.string.size_small
    IconSize.MEDIUM -> R.string.size_medium
    IconSize.LARGE -> R.string.size_large
}

@StringRes
private fun ClockStyle.labelRes(): Int = when (this) {
    ClockStyle.HERO -> R.string.clock_hero
    ClockStyle.MONO -> R.string.clock_mono
    ClockStyle.HALO -> R.string.clock_halo
    ClockStyle.PLATE -> R.string.clock_plate
}

@StringRes
private fun FontChoice.labelRes(): Int = when (this) {
    FontChoice.SANS -> R.string.font_sans
    FontChoice.SERIF -> R.string.font_serif
    FontChoice.MONO -> R.string.font_mono
    FontChoice.CUSTOM -> R.string.font_custom
}

@StringRes
private fun AnalogClockStyle.labelRes(): Int = when (this) {
    AnalogClockStyle.INDEX -> R.string.analog_index
    AnalogClockStyle.NUMERALS -> R.string.analog_numerals
    AnalogClockStyle.GIRIH -> R.string.analog_girih
    AnalogClockStyle.ARC -> R.string.analog_arc
}

@StringRes
private fun WidgetSkin.labelRes(): Int = when (this) {
    WidgetSkin.CRISP -> R.string.widget_skin_crisp
    WidgetSkin.SKETCH_MATCH -> R.string.widget_skin_sketch
}

@StringRes
private fun WidgetBackground.labelRes(): Int = when (this) {
    WidgetBackground.TRANSPARENT -> R.string.widget_bg_transparent
    WidgetBackground.SOFT_SCRIM -> R.string.widget_bg_soft
    WidgetBackground.SOLID_CARD -> R.string.widget_bg_solid
}

@StringRes
private fun BuiltInWidgetKind.labelRes(): Int = when (this) {
    BuiltInWidgetKind.ANALOG_CLOCK -> R.string.widget_kind_analog
    BuiltInWidgetKind.TRIPLE_CALENDAR -> R.string.widget_kind_triple
    BuiltInWidgetKind.MOON_SUN -> R.string.widget_kind_moon_sun
    BuiltInWidgetKind.BATTERY -> R.string.widget_kind_battery
    BuiltInWidgetKind.PRAYER_QIBLA -> R.string.widget_kind_prayer
}

@StringRes
private fun ClockTimeFormat.labelRes(): Int = when (this) {
    ClockTimeFormat.SYSTEM -> R.string.clock_fmt_system
    ClockTimeFormat.H24 -> R.string.clock_fmt_24
    ClockTimeFormat.H12 -> R.string.clock_fmt_12
}

@StringRes
private fun DoubleTapAction.labelRes(): Int = when (this) {
    DoubleTapAction.NONE -> R.string.double_tap_none
    DoubleTapAction.LOCK_SCREEN -> R.string.double_tap_lock
    DoubleTapAction.OPEN_DRAWER -> R.string.double_tap_drawer
    DoubleTapAction.CONTROL_CENTER -> R.string.double_tap_cc
    DoubleTapAction.SETTINGS -> R.string.double_tap_settings
}
