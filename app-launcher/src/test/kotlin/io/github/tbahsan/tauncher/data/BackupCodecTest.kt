package io.github.tbahsan.tauncher.data

import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockAlignment
import io.github.tbahsan.tauncher.theming.ClockSize
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.ClockTimeFormat
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.FontChoice
import io.github.tbahsan.tauncher.theming.GirihPattern
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconSize
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.PrayerMethod
import io.github.tbahsan.tauncher.theming.ThemeMode
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden tests for the `taunch/1` single-file JSON backup codec
 * (PROJECT.md §2 rows 16 & 19, §12 G6).
 */
class BackupCodecTest {

    @Test
    fun roundTripsFullSettingsAndLayout() {
        val original = TauncherBackup(
            settings = LauncherSettings(
                themeMode = ThemeMode.DARK,
                geometryEnabled = true,
                girihPattern = GirihPattern.KHATAM,
                girihWeight = GirihWeight.BOLD,
                gridColumns = 5,
                drawerGridColumns = 6,
                dockSize = 5,
                showLabels = false,
                iconShape = IconShape.Squircle,
                iconSize = IconSize.LARGE,
                clockStyle = ClockStyle.PLATE,
                showHomeClock = false,
                clockAlignment = ClockAlignment.CENTER,
                clockScale = ClockSize.LARGE,
                showClockDate = false,
                showClockSeconds = true,
                analogClockStyle = AnalogClockStyle.GIRIH,
                fontChoice = FontChoice.SERIF,
                showStatusStrip = false,
                showStatusSim = false,
                showWidgets = true,
                widgetSkin = WidgetSkin.SKETCH_MATCH,
                widgetBackground = WidgetBackground.SOFT_SCRIM,
                iconPackPackage = "io.github.tbahsan.tauncher.iconpack",
                calendarSystem = CalendarSystem.BANGLA,
                tripleCalendarStrip = true,
                prayerTimesEnabled = true,
                prayerCityId = "istanbul",
                prayerMethod = PrayerMethod.MWL,
                hanafiAsr = true,
                drawerSort = DrawerSort.RECENT_INSTALL,
                showDrawerIndexRail = false,
                drawerAutoFocusSearch = true,
                notificationBadgesEnabled = true,
                doubleTapAction = DoubleTapAction.LOCK_SCREEN,
                clockTimeFormat = ClockTimeFormat.H12,
                motionScale = 1.5f,
                showAllAppsButton = true,
                frostedGlass = false,
            ),
            layout = HomeLayout(
                custom = true,
                order = listOf("org.mozilla.firefox", "com.whatsapp", "org.videolan.vlc"),
                dock = listOf("com.android.dialer", "org.mozilla.firefox"),
                hidden = setOf("com.example.hidden"),
                hiddenPinHash = HomeOrderLogic.hashPin("2468"),
                widgetStack = listOf(BuiltInWidgetKind.ANALOG_CLOCK.name, BuiltInWidgetKind.BATTERY.name),
                widgetBgOverrides = mapOf(BuiltInWidgetKind.BATTERY.name to WidgetBgOverride.SOLID_CARD),
                folders = listOf(
                    HomeFolder(id = "f-1", name = "Social", packages = listOf("com.whatsapp", "org.telegram")),
                ),
                placements = listOf(
                    GridPlacement("app_1", PlacementKind.APP, "org.mozilla.firefox", page = 0, col = 1, row = 3),
                ),
                pageCount = 3,
                customLabels = mapOf("org.mozilla.firefox" to "Browser"),
                quickNote = "Test note",
            ),
        )

        val json = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(json).getOrThrow()
        assertEquals(original, decoded)
    }

    @Test
    fun rejectsUnknownSchemaVersion() {
        val bad = """{"schema":"taunch/99","settings":{},"layout":{}}"""
        assertTrue(BackupCodec.decode(bad).isFailure)
    }

    @Test
    fun fallsBackGracefullyForUnknownEnumValues() {
        val futureEnum = """
            {
              "schema": "taunch/1",
              "settings": {
                "themeMode": "FUTURE_MODE",
                "girihPattern": "UNKNOWN_PATTERN",
                "gridColumns": 99
              },
              "layout": { "custom": false }
            }
        """.trimIndent()
        val decoded = BackupCodec.decode(futureEnum).getOrThrow()
        assertEquals(ThemeMode.SYSTEM, decoded.settings.themeMode)
        assertEquals(GirihPattern.LATTICE, decoded.settings.girihPattern)
        assertEquals(6, decoded.settings.gridColumns)
    }
}
