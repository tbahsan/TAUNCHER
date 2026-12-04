package io.github.tbahsan.tauncher.data

import io.github.tbahsan.tauncher.theming.AnalogClockStyle
import io.github.tbahsan.tauncher.theming.CalendarSystem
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
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin

/**
 * Complete snapshot exported to / restored from one `taunch/1` JSON file
 * via Storage Access Framework (PROJECT.md §2 rows 16 & 19).
 *
 * Pure Kotlin — zero external JSON libraries, zero Android dependencies,
 * deterministic output, and golden-tested on the JVM.
 */
data class TauncherBackup(
    val schema: String = SCHEMA_V1,
    val settings: LauncherSettings,
    val layout: HomeLayout,
) {
    companion object {
        const val SCHEMA_V1 = "taunch/1"
    }
}

object BackupCodec {

    fun encode(backup: TauncherBackup): String {
        val s = backup.settings
        val l = backup.layout
        return buildString {
            append("{\n")
            append("  \"schema\": ").append(jsonStr(backup.schema)).append(",\n")
            append("  \"settings\": {\n")
            append("    \"themeMode\": ").append(jsonStr(s.themeMode.name)).append(",\n")
            append("    \"geometryEnabled\": ").append(s.geometryEnabled).append(",\n")
            append("    \"girihPattern\": ").append(jsonStr(s.girihPattern.name)).append(",\n")
            append("    \"girihWeight\": ").append(jsonStr(s.girihWeight.name)).append(",\n")
            append("    \"gridColumns\": ").append(s.gridColumns).append(",\n")
            append("    \"drawerGridColumns\": ").append(s.drawerGridColumns).append(",\n")
            append("    \"dockSize\": ").append(s.dockSize).append(",\n")
            append("    \"showLabels\": ").append(s.showLabels).append(",\n")
            append("    \"iconShape\": ").append(jsonStr(s.iconShape.name)).append(",\n")
            append("    \"iconSize\": ").append(jsonStr(s.iconSize.name)).append(",\n")
            append("    \"clockStyle\": ").append(jsonStr(s.clockStyle.name)).append(",\n")
            append("    \"analogClockStyle\": ").append(jsonStr(s.analogClockStyle.name)).append(",\n")
            append("    \"fontChoice\": ").append(jsonStr(s.fontChoice.name)).append(",\n")
            append("    \"showStatusStrip\": ").append(s.showStatusStrip).append(",\n")
            append("    \"showWidgets\": ").append(s.showWidgets).append(",\n")
            append("    \"widgetSkin\": ").append(jsonStr(s.widgetSkin.name)).append(",\n")
            append("    \"widgetBackground\": ").append(jsonStr(s.widgetBackground.name)).append(",\n")
            append("    \"iconPackPackage\": ").append(jsonNullableStr(s.iconPackPackage)).append(",\n")
            append("    \"calendarSystem\": ").append(jsonStr(s.calendarSystem.name)).append(",\n")
            append("    \"tripleCalendarStrip\": ").append(s.tripleCalendarStrip).append(",\n")
            append("    \"prayerTimesEnabled\": ").append(s.prayerTimesEnabled).append(",\n")
            append("    \"prayerCityId\": ").append(jsonStr(s.prayerCityId)).append(",\n")
            append("    \"prayerMethod\": ").append(jsonStr(s.prayerMethod.name)).append(",\n")
            append("    \"hanafiAsr\": ").append(s.hanafiAsr).append(",\n")
            append("    \"wallpaperSource\": ").append(jsonStr(s.wallpaperSource.name)).append(",\n")
            append("    \"drawerSort\": ").append(jsonStr(s.drawerSort.name)).append(",\n")
            append("    \"showDrawerIndexRail\": ").append(s.showDrawerIndexRail).append(",\n")
            append("    \"drawerAutoFocusSearch\": ").append(s.drawerAutoFocusSearch).append(",\n")
            append("    \"notificationBadgesEnabled\": ").append(s.notificationBadgesEnabled).append(",\n")
            append("    \"doubleTapAction\": ").append(jsonStr(s.doubleTapAction.name)).append(",\n")
            append("    \"clockTimeFormat\": ").append(jsonStr(s.clockTimeFormat.name)).append(",\n")
            append("    \"motionScale\": ").append(s.motionScale).append("\n")
            append("  },\n")
            append("  \"layout\": {\n")
            append("    \"custom\": ").append(l.custom).append(",\n")
            append("    \"order\": ").append(jsonStringArray(l.order)).append(",\n")
            append("    \"dock\": ").append(jsonStringArray(l.dock)).append(",\n")
            append("    \"hidden\": ").append(jsonStringArray(l.hidden.sorted())).append(",\n")
            append("    \"hiddenPinHash\": ").append(jsonNullableStr(l.hiddenPinHash)).append(",\n")
            append("    \"folders\": ").append(jsonFoldersArray(l.folders)).append(",\n")
            append("    \"widgetStack\": ").append(jsonStringArray(l.widgetStack)).append(",\n")
            append("    \"widgetBgOverrides\": ").append(jsonOverrideMap(l.widgetBgOverrides)).append("\n")
            append("  }\n")
            append("}\n")
        }
    }

    /** Decode a `taunch/1` JSON string. Returns Failure on invalid or unsupported files. */
    fun decode(raw: String): Result<TauncherBackup> = runCatching {
        val root = MiniJson(raw).parseObject()
        val schema = root["schema"] as? String
            ?: throw IllegalArgumentException("Missing schema field")
        if (schema != TauncherBackup.SCHEMA_V1) {
            throw IllegalArgumentException("Unsupported backup schema: $schema")
        }

        @Suppress("UNCHECKED_CAST")
        val sMap = root["settings"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val lMap = root["layout"] as? Map<String, Any?> ?: emptyMap()

        val defaults = LauncherSettings()
        val parsedFont = enumOrDefault(sMap["fontChoice"], FontChoice.entries, defaults.fontChoice)
        val settings = LauncherSettings(
            themeMode = enumOrDefault(sMap["themeMode"], ThemeMode.entries, defaults.themeMode),
            geometryEnabled = (sMap["geometryEnabled"] as? Boolean) ?: defaults.geometryEnabled,
            girihPattern = enumOrDefault(sMap["girihPattern"], GirihPattern.entries, defaults.girihPattern),
            girihWeight = enumOrDefault(sMap["girihWeight"], GirihWeight.entries, defaults.girihWeight),
            gridColumns = ((sMap["gridColumns"] as? Number)?.toInt() ?: defaults.gridColumns).coerceIn(3, 6),
            drawerGridColumns = ((sMap["drawerGridColumns"] as? Number)?.toInt() ?: defaults.drawerGridColumns).coerceIn(4, 7),
            dockSize = ((sMap["dockSize"] as? Number)?.toInt() ?: defaults.dockSize).coerceIn(3, 5),
            showLabels = (sMap["showLabels"] as? Boolean) ?: defaults.showLabels,
            iconShape = enumOrDefault(sMap["iconShape"], IconShape.entries, defaults.iconShape),
            iconSize = enumOrDefault(sMap["iconSize"], IconSize.entries, defaults.iconSize),
            clockStyle = enumOrDefault(sMap["clockStyle"], ClockStyle.entries, defaults.clockStyle),
            analogClockStyle = enumOrDefault(sMap["analogClockStyle"], AnalogClockStyle.entries, defaults.analogClockStyle),
            // User-installed SAF fonts are app-private files; safely fall back to Sans on restore.
            fontChoice = if (parsedFont == FontChoice.CUSTOM) FontChoice.SANS else parsedFont,
            customFontPath = null,
            showStatusStrip = (sMap["showStatusStrip"] as? Boolean) ?: defaults.showStatusStrip,
            showWidgets = (sMap["showWidgets"] as? Boolean) ?: defaults.showWidgets,
            widgetSkin = enumOrDefault(sMap["widgetSkin"], WidgetSkin.entries, defaults.widgetSkin),
            widgetBackground = enumOrDefault(sMap["widgetBackground"], WidgetBackground.entries, defaults.widgetBackground),
            iconPackPackage = sMap["iconPackPackage"] as? String,
            calendarSystem = enumOrDefault(sMap["calendarSystem"], CalendarSystem.entries, defaults.calendarSystem),
            tripleCalendarStrip = (sMap["tripleCalendarStrip"] as? Boolean) ?: defaults.tripleCalendarStrip,
            prayerTimesEnabled = (sMap["prayerTimesEnabled"] as? Boolean) ?: defaults.prayerTimesEnabled,
            prayerCityId = (sMap["prayerCityId"] as? String)?.ifBlank { null } ?: defaults.prayerCityId,
            prayerMethod = enumOrDefault(sMap["prayerMethod"], PrayerMethod.entries, defaults.prayerMethod),
            hanafiAsr = (sMap["hanafiAsr"] as? Boolean) ?: defaults.hanafiAsr,
            // Note: photo wallpaper content URIs are device-scoped grants and do
            // not transfer across devices; always restore to BUNDLED_GIRIH safely.
            wallpaperSource = WallpaperSource.BUNDLED_GIRIH,
            wallpaperUri = null,
            drawerSort = enumOrDefault(sMap["drawerSort"], DrawerSort.entries, defaults.drawerSort),
            showDrawerIndexRail = (sMap["showDrawerIndexRail"] as? Boolean) ?: defaults.showDrawerIndexRail,
            drawerAutoFocusSearch = (sMap["drawerAutoFocusSearch"] as? Boolean) ?: defaults.drawerAutoFocusSearch,
            notificationBadgesEnabled = (sMap["notificationBadgesEnabled"] as? Boolean) ?: defaults.notificationBadgesEnabled,
            doubleTapAction = enumOrDefault(sMap["doubleTapAction"], DoubleTapAction.entries, defaults.doubleTapAction),
            clockTimeFormat = enumOrDefault(sMap["clockTimeFormat"], ClockTimeFormat.entries, defaults.clockTimeFormat),
            motionScale = ((sMap["motionScale"] as? Number)?.toFloat() ?: defaults.motionScale)
                .let { if (it <= 0f) 0f else it.coerceIn(0.5f, 2.0f) },
        )

        @Suppress("UNCHECKED_CAST")
        val rawFolders = lMap["folders"] as? List<*> ?: emptyList<Any?>()
        val folders = rawFolders.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val fm = item as? Map<String, Any?> ?: return@mapNotNull null
            val id = (fm["id"] as? String)?.ifBlank { null } ?: return@mapNotNull null
            val name = (fm["name"] as? String)?.ifBlank { null } ?: return@mapNotNull null
            val pkgs = stringList(fm["packages"])
            if (pkgs.isEmpty()) null else HomeFolder(id, name, pkgs)
        }

        @Suppress("UNCHECKED_CAST")
        val rawOverrides = lMap["widgetBgOverrides"] as? Map<String, Any?>
        val overrides = LinkedHashMap<String, WidgetBgOverride>()
        if (rawOverrides != null) {
            for ((k, v) in rawOverrides) {
                val parsed = enumOrDefault(v, WidgetBgOverride.entries, WidgetBgOverride.INHERIT)
                if (parsed != WidgetBgOverride.INHERIT) overrides[k] = parsed
            }
        }
        val stack = stringList(lMap["widgetStack"]).ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }

        val layout = HomeLayout(
            custom = (lMap["custom"] as? Boolean) ?: false,
            order = stringList(lMap["order"]),
            dock = stringList(lMap["dock"]),
            hidden = stringList(lMap["hidden"]).toSet(),
            hiddenPinHash = lMap["hiddenPinHash"] as? String,
            folders = folders,
            widgetStack = stack,
            widgetBgOverrides = overrides,
            hostWidgetIds = emptyList(),
        )

        TauncherBackup(schema = schema, settings = settings, layout = layout)
    }

    private fun <E : Enum<E>> enumOrDefault(raw: Any?, entries: List<E>, fallback: E): E {
        val name = raw as? String ?: return fallback
        return entries.firstOrNull { it.name == name } ?: fallback
    }

    private fun stringList(raw: Any?): List<String> =
        (raw as? List<*>)?.mapNotNull { it as? String }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun jsonNullableStr(value: String?): String = if (value == null) "null" else jsonStr(value)

    private fun jsonStringArray(items: List<String>): String =
        items.joinToString(prefix = "[", postfix = "]") { jsonStr(it) }

    private fun jsonOverrideMap(map: Map<String, WidgetBgOverride>): String {
        if (map.isEmpty()) return "{}"
        return map.entries.sortedBy { it.key }
            .joinToString(prefix = "{", postfix = "}") { "${jsonStr(it.key)}:${jsonStr(it.value.name)}" }
    }

    private fun jsonFoldersArray(folders: List<HomeFolder>): String {
        if (folders.isEmpty()) return "[]"
        return folders.joinToString(prefix = "[", postfix = "]") { f ->
            "{\"id\":${jsonStr(f.id)},\"name\":${jsonStr(f.name)},\"packages\":${jsonStringArray(f.packages)}}"
        }
    }

    private fun jsonStr(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    /** Minimal RFC 8259 JSON parser (zero dependencies, pure JVM). */
    private class MiniJson(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWs()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                skipWs()
                map[key] = parseValue()
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                skipWs()
                list.add(parseValue())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWs()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected '$ch' at $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Bad escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (pos < src.length && src[pos] == '-') pos++
            while (pos < src.length && src[pos] in "0123456789.eE+-") pos++
            val token = src.substring(start, pos)
            return if ('.' in token || 'e' in token || 'E' in token) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("Expected $lit at $pos")
            pos += lit.length
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at $pos")
            }
            pos++
        }

        private fun peek(): Char {
            if (pos >= src.length) throw IllegalArgumentException("Unexpected EOF")
            return src[pos]
        }

        private fun skipWs() {
            while (pos < src.length && src[pos] in " \t\r\n") pos++
        }
    }
}
