package io.github.tbahsan.tauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.WebShortcut
import io.github.tbahsan.tauncher.data.WebShortcuts
import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.BadgeStyle
import io.github.tbahsan.tauncher.theming.BuiltInIconStyle
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockAlignment
import io.github.tbahsan.tauncher.theming.ClockSize
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.DrawerMotionEffect
import io.github.tbahsan.tauncher.theming.FolderMotionEffect
import io.github.tbahsan.tauncher.theming.FontChoice
import io.github.tbahsan.tauncher.theming.GirihPattern
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconSize
import io.github.tbahsan.tauncher.theming.IconSwipeAction
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.PageMotionEffect
import io.github.tbahsan.tauncher.theming.PrayerMethod
import io.github.tbahsan.tauncher.theming.SwipeDownAction
import io.github.tbahsan.tauncher.theming.TapMotionEffect
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.TripleCalendarLayout
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetSkin
import io.github.tbahsan.tauncher.theming.calendar.PrayerSolarEngine

/**
 * Floating translucent bottom studio (v0.4.0) anchored over the live scaled Home Screen.
 * Every selection updates the live home screen directly above without blocking the view.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeStudioSheet(
    settings: LauncherSettings,
    iconPacks: List<InstalledIconPack>,
    webShortcuts: List<WebShortcut> = WebShortcut.DEFAULTS,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onSave: (LauncherSettings) -> Unit,
    onAddWebShortcut: (name: String, url: String) -> Unit = { _, _ -> },
    onUpdateWebShortcut: (id: String, name: String, url: String) -> Unit = { _, _, _ -> },
    onRemoveWebShortcut: (id: String) -> Unit = {},
    onPickWallpaper: () -> Unit,
    onPickCustomFont: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenAdvancedSettings: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current

    fun tick() {
        if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val surfaceAlpha = if (settings.frostedGlass) DesignTokens.StudioSurfaceAlpha else 0.97f

    Box(modifier = Modifier.fillMaxSize()) {
        // Transparent top touch region closes the studio while letting the live Home Screen shine through.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.54f)
                .align(Alignment.TopCenter)
                .clickable(onClick = onDismiss),
        )

        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = cs.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.50f)
                .align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Header + Advanced Settings shortcut + Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        onDismiss()
                        onOpenAdvancedSettings()
                    }) {
                        TauncherIcon(TauncherGlyph.SETTINGS, tint = cs.onSurface, size = 15.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_advanced))
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.onSurface,
                        contentColor = cs.surface,
                        modifier = Modifier.clickable(onClick = onDismiss),
                    ) {
                        Text(
                            text = stringResource(R.string.done),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // 5 bespoke icon tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    StudioTabPill(TauncherGlyph.WALLPAPER, stringResource(R.string.studio_tab_theme), activeTab == 0, Modifier.weight(1f)) {
                        tick(); activeTab = 0
                    }
                    StudioTabPill(TauncherGlyph.CLOCK, stringResource(R.string.studio_tab_clock), activeTab == 1, Modifier.weight(1f)) {
                        tick(); activeTab = 1
                    }
                    StudioTabPill(TauncherGlyph.GRID, stringResource(R.string.studio_tab_icons), activeTab == 2, Modifier.weight(1f)) {
                        tick(); activeTab = 2
                    }
                    StudioTabPill(TauncherGlyph.MOTION, stringResource(R.string.studio_tab_motion), activeTab == 3, Modifier.weight(1f)) {
                        tick(); activeTab = 3
                    }
                    StudioTabPill(TauncherGlyph.COMPASS, stringResource(R.string.studio_tab_shortcuts), activeTab == 4, Modifier.weight(1f)) {
                        tick(); activeTab = 4
                    }
                }

                HorizontalDivider(color = cs.outlineVariant)

                // Scrollable live controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (activeTab) {
                        0 -> ThemeStudioTab(settings, onSave = { tick(); onSave(it) }, onPickWallpaper = onPickWallpaper)
                        1 -> ClockWidgetStudioTab(settings, onSave = { tick(); onSave(it) }, onRequestLocationPermission = onRequestLocationPermission)
                        2 -> IconsGridStudioTab(settings, iconPacks, onSave = { tick(); onSave(it) }, onPickCustomFont = onPickCustomFont)
                        3 -> MotionGesturesStudioTab(settings, onSave = { tick(); onSave(it) })
                        4 -> ShortcutsStudioTab(
                            shortcuts = webShortcuts,
                            onAdd = { n, u -> tick(); onAddWebShortcut(n, u) },
                            onUpdate = { id, n, u -> tick(); onUpdateWebShortcut(id, n, u) },
                            onRemove = { id -> tick(); onRemoveWebShortcut(id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabPill(
    glyph: TauncherGlyph,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) cs.primary else cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            TauncherIcon(glyph, tint = if (selected) cs.onPrimary else cs.onSurface, size = 14.dp)
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) cs.onPrimary else cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class StudioPreset(
    val labelRes: Int,
    val apply: (LauncherSettings) -> LauncherSettings,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeStudioTab(
    settings: LauncherSettings,
    onSave: (LauncherSettings) -> Unit,
    onPickWallpaper: () -> Unit,
) {
    val presets = listOf(
        StudioPreset(R.string.preset_noir_glass) {
            it.copy(themeMode = ThemeMode.DARK, geometryEnabled = true, girihPattern = GirihPattern.LATTICE, girihWeight = GirihWeight.SUBTLE, frostedGlass = true, widgetSkin = WidgetSkin.MATCH_ICONS, widgetBackground = WidgetBackground.TRANSPARENT, fontChoice = FontChoice.SANS, clockStyle = ClockStyle.HERO, clockAlignment = ClockAlignment.START, clockScale = ClockSize.MEDIUM, wallpaperSource = WallpaperSource.BUNDLED_GIRIH, autoWallpaperScrim = true, materialYouEnabled = false)
        },
        StudioPreset(R.string.preset_solar_paper) {
            it.copy(themeMode = ThemeMode.LIGHT, geometryEnabled = false, girihPattern = GirihPattern.LATTICE, girihWeight = GirihWeight.OFF, frostedGlass = false, widgetSkin = WidgetSkin.CRISP, widgetBackground = WidgetBackground.SOFT_SCRIM, fontChoice = FontChoice.SERIF, clockStyle = ClockStyle.PLATE, clockAlignment = ClockAlignment.START, clockScale = ClockSize.MEDIUM, wallpaperSource = WallpaperSource.BUNDLED_GIRIH, autoWallpaperScrim = true, materialYouEnabled = false)
        },
        StudioPreset(R.string.preset_graphite_frost) {
            it.copy(themeMode = ThemeMode.DARK, geometryEnabled = true, girihPattern = GirihPattern.KHATAM, girihWeight = GirihWeight.SUBTLE, frostedGlass = true, widgetSkin = WidgetSkin.MATCH_ICONS, widgetBackground = WidgetBackground.SOFT_SCRIM, fontChoice = FontChoice.SANS, clockStyle = ClockStyle.MONO, clockAlignment = ClockAlignment.START, clockScale = ClockSize.MEDIUM, wallpaperSource = WallpaperSource.BUNDLED_GIRIH, autoWallpaperScrim = true, materialYouEnabled = false)
        },
        StudioPreset(R.string.preset_oled_arch) {
            it.copy(themeMode = ThemeMode.DARK, geometryEnabled = true, girihPattern = GirihPattern.MIHRAB, girihWeight = GirihWeight.SUBTLE, frostedGlass = true, widgetSkin = WidgetSkin.MONOCHROME, widgetBackground = WidgetBackground.TRANSPARENT, fontChoice = FontChoice.SANS, clockStyle = ClockStyle.HERO, clockAlignment = ClockAlignment.START, clockScale = ClockSize.LARGE, wallpaperSource = WallpaperSource.BUNDLED_GIRIH, autoWallpaperScrim = true, materialYouEnabled = false)
        },
    )

    StudioSection(stringResource(R.string.studio_presets)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            presets.forEach { preset ->
                TauncherOptionPill(
                    label = stringResource(preset.labelRes),
                    selected = false,
                    onClick = { onSave(preset.apply(settings)) },
                )
            }
        }
    }

    StudioSection(stringResource(R.string.settings_theme)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (mode in ThemeMode.entries) {
                TauncherOptionPill(
    label = mode.label,
    selected = settings.themeMode == mode,
    onClick = { onSave(settings.copy(themeMode = mode)) },
)
            }
        }
    }

    StudioSection(stringResource(R.string.settings_wallpaper)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TauncherOptionPill(
                label = stringResource(R.string.wallpaper_bundled),
                selected = settings.wallpaperSource == WallpaperSource.BUNDLED_GIRIH,
                onClick = { onSave(settings.copy(wallpaperSource = WallpaperSource.BUNDLED_GIRIH)) },
            )
            TauncherOptionPill(
                label = stringResource(R.string.wallpaper_photo),
                selected = settings.wallpaperSource == WallpaperSource.USER_PHOTO,
                onClick = onPickWallpaper,
            )
        }
    }

    StudioSwitchRow(stringResource(R.string.settings_frosted_glass), settings.frostedGlass) {
        onSave(settings.copy(frostedGlass = it))
    }

    if (settings.wallpaperSource == WallpaperSource.USER_PHOTO) {
        StudioSwitchRow(stringResource(R.string.settings_auto_scrim), settings.autoWallpaperScrim) {
            onSave(settings.copy(autoWallpaperScrim = it))
        }
        StudioSwitchRow(stringResource(R.string.settings_sync_lock_wall), settings.syncLockWallpaper) {
            onSave(settings.copy(syncLockWallpaper = it))
        }
    }

    StudioSwitchRow(stringResource(R.string.settings_girih), settings.geometryEnabled) {
        onSave(settings.copy(geometryEnabled = it))
    }

    if (settings.geometryEnabled || settings.wallpaperSource == WallpaperSource.BUNDLED_GIRIH) {
        StudioSection(stringResource(R.string.settings_girih_pattern)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (p in GirihPattern.entries) {
                    TauncherOptionPill(
    label = p.label,
    selected = settings.girihPattern == p,
    onClick = { onSave(settings.copy(girihPattern = p)) },
)
                }
            }
        }
        if (settings.geometryEnabled) {
            StudioSection(stringResource(R.string.settings_girih_weight)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (w in GirihWeight.entries) {
                        TauncherOptionPill(
    label = w.label,
    selected = settings.girihWeight == w,
    onClick = { onSave(settings.copy(girihWeight = w)) },
)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockWidgetStudioTab(
    settings: LauncherSettings,
    onSave: (LauncherSettings) -> Unit,
    onRequestLocationPermission: () -> Unit,
) {
    StudioSwitchRow(stringResource(R.string.settings_show_home_clock), settings.showHomeClock) {
        onSave(settings.copy(showHomeClock = it))
    }

    if (settings.showHomeClock) {
        StudioSection(stringResource(R.string.settings_clock_style)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (style in ClockStyle.entries) {
                    TauncherOptionPill(
                        label = style.label,
                        selected = settings.clockStyle == style,
                        onClick = { onSave(settings.copy(clockStyle = style)) },
                    )
                }
            }
        }

        StudioSection(stringResource(R.string.settings_clock_align)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (al in ClockAlignment.entries) {
                    TauncherOptionPill(
                        label = al.label,
                        selected = settings.clockAlignment == al,
                        onClick = { onSave(settings.copy(clockAlignment = al)) },
                    )
                }
            }
        }

        StudioSection(stringResource(R.string.settings_clock_size)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (sz in ClockSize.entries) {
                    TauncherOptionPill(
                        label = sz.label,
                        selected = settings.clockScale == sz,
                        onClick = { onSave(settings.copy(clockScale = sz)) },
                    )
                }
            }
        }

        StudioSwitchRow(stringResource(R.string.settings_clock_date), settings.showClockDate) {
            onSave(settings.copy(showClockDate = it))
        }
        StudioSwitchRow(stringResource(R.string.settings_clock_seconds), settings.showClockSeconds) {
            onSave(settings.copy(showClockSeconds = it))
        }
    }

    StudioSection(stringResource(R.string.settings_clock_format)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (fmt in ClockTimeFormat.entries) {
                TauncherOptionPill(
                    label = fmt.label,
                    selected = settings.clockTimeFormat == fmt,
                    onClick = { onSave(settings.copy(clockTimeFormat = fmt)) },
                )
            }
        }
    }

    StudioSwitchRow(stringResource(R.string.settings_show_widgets), settings.showWidgets) {
        onSave(settings.copy(showWidgets = it))
    }

    if (settings.showWidgets) {
        StudioSection(stringResource(R.string.settings_widget_skin)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (sk in WidgetSkin.entries) {
                    TauncherOptionPill(
                        label = sk.label,
                        selected = settings.widgetSkin == sk,
                        onClick = { onSave(settings.copy(widgetSkin = sk)) },
                    )
                }
            }
        }
        val bgEnabled = settings.widgetBackground != WidgetBackground.TRANSPARENT
        StudioSwitchRow(stringResource(R.string.settings_widget_bg_enable), bgEnabled) { enabled ->
            onSave(
                settings.copy(
                    widgetBackground = if (enabled) WidgetBackground.SOFT_SCRIM else WidgetBackground.TRANSPARENT,
                ),
            )
        }
        if (bgEnabled) {
            StudioSection(stringResource(R.string.settings_widget_bg)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (bg in WidgetBackground.entries) {
                        TauncherOptionPill(
                            label = bg.label,
                            selected = settings.widgetBackground == bg,
                            onClick = { onSave(settings.copy(widgetBackground = bg)) },
                        )
                    }
                }
            }
        }
        StudioSection(stringResource(R.string.settings_analog_style)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (st in AnalogClockStyle.entries) {
                    TauncherOptionPill(
                        label = st.label,
                        selected = settings.analogClockStyle == st,
                        onClick = { onSave(settings.copy(analogClockStyle = st)) },
                    )
                }
            }
        }
        StudioSection(stringResource(R.string.settings_triple_cal_layout)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (l in TripleCalendarLayout.entries) {
                    TauncherOptionPill(
                        label = l.label,
                        selected = settings.tripleCalendarLayout == l,
                        onClick = { onSave(settings.copy(tripleCalendarLayout = l)) },
                    )
                }
            }
        }
    }

    StudioSection(stringResource(R.string.settings_calendar)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (sys in CalendarSystem.entries) {
                TauncherOptionPill(
                    label = sys.label,
                    selected = settings.calendarSystem == sys,
                    onClick = { onSave(settings.copy(calendarSystem = sys)) },
                )
            }
        }
    }
    StudioSwitchRow(stringResource(R.string.settings_triple_calendar), settings.tripleCalendarStrip) {
        onSave(settings.copy(tripleCalendarStrip = it))
    }

    StudioSwitchRow(stringResource(R.string.settings_status_strip), settings.showStatusStrip) {
        onSave(settings.copy(showStatusStrip = it))
    }
    if (settings.showStatusStrip) {
        StudioSwitchRow(stringResource(R.string.settings_status_sim), settings.showStatusSim) {
            onSave(settings.copy(showStatusSim = it))
        }
        StudioSwitchRow(stringResource(R.string.settings_status_clock), settings.showStatusClock) {
            onSave(settings.copy(showStatusClock = it))
        }
        StudioSwitchRow(stringResource(R.string.settings_status_speed), settings.showStatusNetworkSpeed) {
            onSave(settings.copy(showStatusNetworkSpeed = it))
        }
    }

    StudioSwitchRow(stringResource(R.string.settings_prayer_enable), settings.prayerTimesEnabled) {
        onSave(settings.copy(prayerTimesEnabled = it))
    }
    if (settings.prayerTimesEnabled) {
        StudioSection(stringResource(R.string.settings_prayer_city)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (city in PrayerSolarEngine.BUNDLED_CITIES) {
                    TauncherOptionPill(
    label = city.name,
    selected = settings.prayerCityId == city.id,
    onClick = { onSave(settings.copy(prayerCityId = city.id)) },
)
                }
            }
        }
        StudioSection(stringResource(R.string.settings_prayer_method)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (m in PrayerMethod.entries) {
                    TauncherOptionPill(
    label = m.label,
    selected = settings.prayerMethod == m,
    onClick = { onSave(settings.copy(prayerMethod = m)) },
)
                }
            }
        }
        StudioSwitchRow(stringResource(R.string.settings_hanafi_asr), settings.hanafiAsr) {
            onSave(settings.copy(hanafiAsr = it))
        }
        OutlinedButton(onClick = onRequestLocationPermission) {
            Text(stringResource(R.string.settings_gps_region))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsGridStudioTab(
    settings: LauncherSettings,
    iconPacks: List<InstalledIconPack>,
    onSave: (LauncherSettings) -> Unit,
    onPickCustomFont: () -> Unit,
) {
    StudioSection(stringResource(R.string.settings_builtin_icon_style)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (st in BuiltInIconStyle.entries) {
                TauncherOptionPill(
    label = st.label,
    selected = settings.iconPackPackage == null && settings.iconStyle == st,
    onClick = { onSave(settings.copy(iconPackPackage = null, iconStyle = st)) },
)
            }
        }
    }

    if (iconPacks.isNotEmpty()) {
        StudioSection(stringResource(R.string.settings_icon_pack)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (pack in iconPacks) {
                    TauncherOptionPill(
    label = pack.label,
    selected = settings.iconPackPackage == pack.packageName,
    onClick = { onSave(settings.copy(iconPackPackage = pack.packageName)) },
)
                }
            }
        }
    }

    StudioSection(stringResource(R.string.settings_icon_shape)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (sh in IconShape.entries) {
                TauncherOptionPill(
    label = sh.label,
    selected = settings.iconShape == sh,
    onClick = { onSave(settings.copy(iconShape = sh)) },
)
            }
        }
    }

    StudioSection(stringResource(R.string.settings_icon_size)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (sz in IconSize.entries) {
                TauncherOptionPill(
    label = sz.label,
    selected = settings.iconSize == sz,
    onClick = { onSave(settings.copy(iconSize = sz)) },
)
            }
        }
    }

    StudioSection(stringResource(R.string.settings_font)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (f in FontChoice.entries) {
                TauncherOptionPill(
    label = f.label,
    selected = settings.fontChoice == f,
    onClick = {
                        if (f == FontChoice.CUSTOM) onPickCustomFont() else onSave(settings.copy(fontChoice = f))
                    },
)
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        StudioSection(stringResource(R.string.settings_home_grid)) {
            StudioStepper(settings.gridColumns, 3..6) { onSave(settings.copy(gridColumns = it)) }
        }
        StudioSection(stringResource(R.string.settings_home_rows)) {
            StudioStepper(settings.gridRows, 4..6) { onSave(settings.copy(gridRows = it)) }
        }
    }

    StudioSwitchRow(stringResource(R.string.settings_show_dock), settings.showDock) {
        onSave(settings.copy(showDock = it))
    }
    if (settings.showDock) {
        StudioSection(stringResource(R.string.settings_dock_size)) {
            StudioStepper(settings.dockSize, 3..5) { onSave(settings.copy(dockSize = it)) }
        }
        StudioSwitchRow(stringResource(R.string.settings_dock_search), settings.dockSearchBar) {
            onSave(settings.copy(dockSearchBar = it))
        }
    }

    StudioSwitchRow(stringResource(R.string.settings_labels), settings.showLabels) {
        onSave(settings.copy(showLabels = it))
    }
    StudioSwitchRow(stringResource(R.string.settings_all_apps_pill), settings.showAllAppsButton) {
        onSave(settings.copy(showAllAppsButton = it))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionGesturesStudioTab(
    settings: LauncherSettings,
    onSave: (LauncherSettings) -> Unit,
) {
    StudioSection(stringResource(R.string.settings_swipe_down)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (act in SwipeDownAction.entries) {
                TauncherOptionPill(
    label = act.label,
    selected = settings.swipeDownAction == act,
    onClick = { onSave(settings.copy(swipeDownAction = act)) },
)
            }
        }
    }

    StudioSection(stringResource(R.string.settings_double_tap)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (act in DoubleTapAction.entries) {
                TauncherOptionPill(
    label = act.label,
    selected = settings.doubleTapAction == act,
    onClick = { onSave(settings.copy(doubleTapAction = act)) },
)
            }
        }
    }

    StudioSection(stringResource(R.string.settings_icon_swipe)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (act in IconSwipeAction.entries) {
                TauncherOptionPill(
                    label = act.label,
                    selected = settings.iconSwipeAction == act,
                    onClick = { onSave(settings.copy(iconSwipeAction = act)) },
                )
            }
        }
    }

    StudioSection(stringResource(R.string.settings_badge_style)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (bs in BadgeStyle.entries) {
                TauncherOptionPill(
    label = bs.label,
    selected = settings.badgeStyle == bs,
    onClick = { onSave(settings.copy(badgeStyle = bs)) },
)
            }
        }
    }
    StudioSwitchRow(stringResource(R.string.settings_notif_preview), settings.showNotificationPreview) {
        onSave(settings.copy(showNotificationPreview = it))
    }

    StudioSwitchRow(stringResource(R.string.settings_haptics), settings.hapticsEnabled) {
        onSave(settings.copy(hapticsEnabled = it))
    }

    StudioSection(stringResource(R.string.settings_motion)) {
        val speeds = listOf(0f to "Off", 0.5f to "0.5×", 1.0f to "1×", 1.5f to "1.5×", 2.0f to "2×")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((scale, lbl) in speeds) {
                TauncherOptionPill(
    label = lbl,
    selected = settings.motionScale == scale,
    onClick = { onSave(settings.copy(motionScale = scale)) },
)
            }
        }
    }

    StudioSection(stringResource(R.string.settings_drawer_effect)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (ef in DrawerMotionEffect.entries) {
                TauncherOptionPill(
                    label = ef.label,
                    selected = settings.drawerEffect == ef,
                    onClick = { onSave(settings.copy(drawerEffect = ef)) },
                )
            }
        }
    }
    StudioSection(stringResource(R.string.settings_cc_effect)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (ef in DrawerMotionEffect.entries) {
                TauncherOptionPill(
                    label = ef.label,
                    selected = settings.controlCenterEffect == ef,
                    onClick = { onSave(settings.copy(controlCenterEffect = ef)) },
                )
            }
        }
    }
    StudioSection(stringResource(R.string.settings_page_effect)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (ef in PageMotionEffect.entries) {
                TauncherOptionPill(
    label = ef.label,
    selected = settings.pageEffect == ef,
    onClick = { onSave(settings.copy(pageEffect = ef)) },
)
            }
        }
    }
    StudioSection(stringResource(R.string.settings_folder_effect)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (ef in FolderMotionEffect.entries) {
                TauncherOptionPill(
    label = ef.label,
    selected = settings.folderEffect == ef,
    onClick = { onSave(settings.copy(folderEffect = ef)) },
)
            }
        }
    }
    StudioSection(stringResource(R.string.settings_tap_effect)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (ef in TapMotionEffect.entries) {
                TauncherOptionPill(
    label = ef.label,
    selected = settings.iconTapEffect == ef,
    onClick = { onSave(settings.copy(iconTapEffect = ef)) },
)
            }
        }
    }
}

@Composable
internal fun ShortcutsStudioTab(
    shortcuts: List<WebShortcut>,
    onAdd: (name: String, url: String) -> Unit,
    onUpdate: (id: String, name: String, url: String) -> Unit,
    onRemove: (id: String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var filterQuery by remember { mutableStateOf("") }
    var dialogOpen by remember { mutableStateOf(false) }
    var editingShortcut by remember { mutableStateOf<WebShortcut?>(null) }
    var draftName by remember { mutableStateOf("") }
    var draftUrl by remember { mutableStateOf("") }

    val shown = remember(filterQuery, shortcuts) { WebShortcuts.search(filterQuery, shortcuts) }

    Text(
        text = stringResource(R.string.web_shortcuts_disclosure),
        style = MaterialTheme.typography.bodySmall,
        color = cs.onSurfaceVariant,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = filterQuery,
            onValueChange = { filterQuery = it },
            label = { Text(stringResource(R.string.web_shortcuts_search)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = {
            editingShortcut = null
            draftName = ""
            draftUrl = ""
            dialogOpen = true
        }) {
            Text(stringResource(R.string.web_shortcuts_add))
        }
    }

    if (shown.isEmpty()) {
        Text(
            text = stringResource(R.string.web_shortcuts_empty),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (sc in shown) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(sc.openUrl, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = {
                            editingShortcut = sc
                            draftName = sc.name
                            draftUrl = sc.url
                            dialogOpen = true
                        }) {
                            Text(stringResource(R.string.app_edit_action))
                        }
                        TextButton(onClick = { onRemove(sc.id) }) {
                            Text(stringResource(R.string.web_shortcuts_delete))
                        }
                    }
                }
            }
        }
    }

    if (dialogOpen) {
        val valid = draftName.trim().isNotEmpty() && WebShortcut.isPlausibleUrl(draftUrl)
        val showUrlError = draftUrl.isNotBlank() && !WebShortcut.isPlausibleUrl(draftUrl)
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = {
                Text(stringResource(if (editingShortcut == null) R.string.web_shortcuts_dialog_add else R.string.web_shortcuts_dialog_edit))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text(stringResource(R.string.web_shortcuts_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        label = { Text(stringResource(R.string.web_shortcuts_url_label)) },
                        isError = showUrlError,
                        supportingText = if (showUrlError) {
                            { Text(stringResource(R.string.web_shortcuts_url_error)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = valid,
                    onClick = {
                        val existing = editingShortcut
                        if (existing == null) onAdd(draftName, draftUrl)
                        else onUpdate(existing.id, draftName, draftUrl)
                        dialogOpen = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { dialogOpen = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun StudioSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun StudioSwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun StudioStepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = CircleShape,
            color = if (value > range.first) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.clickable(enabled = value > range.first) { onChange(value - 1) },
        ) {
            Text("−", style = MaterialTheme.typography.titleMedium, color = if (value > range.first) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
        Text(value.toString(), style = MaterialTheme.typography.titleMedium)
        Surface(
            shape = CircleShape,
            color = if (value < range.last) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.clickable(enabled = value < range.last) { onChange(value + 1) },
        ) {
            Text("+", style = MaterialTheme.typography.titleMedium, color = if (value < range.last) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
}
