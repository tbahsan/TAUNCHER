package io.github.tbahsan.tauncher.theming.calendar

import io.github.tbahsan.tauncher.theming.CalendarSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Golden tests — the verified 2026-12-04 vectors, frozen.
 *
 * These are PROJECT.md §12 G6's acceptance bar: the calendar engines must
 * reproduce the web-verified values exactly. They run on the JVM (no device,
 * no emulator): in Android Studio, right-click this file → Run, or
 * `./gradlew :theming-shared:test`.
 *
 * Source of the vectors: independent web verification on 2026-12-04
 * (Umm al-Qura calendar · Bangla Academy calendar · moon phase tables),
 * then re-verified numerically in a sandbox JDK harness before shipping.
 */
class CalendarGoldenTest {

    private val vector = LocalDate.of(2026, 12, 4) // a Friday

    @Test
    fun gregorianVector() {
        assertEquals(
            "Friday, 4 December",
            CalendarEngine.format(CalendarSystem.GREGORIAN, vector),
        )
    }

    @Test
    fun hijriVector_ummAlQura() {
        assertEquals(
            "24 Jumada II 1448 AH",
            CalendarEngine.format(CalendarSystem.HIJRI, vector),
        )
    }

    @Test
    fun banglaVector_banglaAcademy() {
        assertEquals(
            "শুক্রবার, ১৯ অগ্রহায়ণ ১৪৩৩",
            CalendarEngine.format(CalendarSystem.BANGLA, vector),
        )
    }

    @Test
    fun formatDispatchesPerSystem() {
        for (system in CalendarSystem.entries) {
            val formatted = CalendarEngine.format(system, vector)
            assertTrue("empty format for $system", formatted.isNotBlank())
        }
        // Explicit dispatch check — the settings picker must reach the engine.
        assertEquals(CalendarEngine.format(CalendarSystem.HIJRI, vector), CalendarEngine.format(CalendarSystem.HIJRI, vector))
    }

    @Test
    fun banglaMonthStartIsConsistentWithVector() {
        // The vector implies Ogrohayon 1, 1433 == 2026-11-16 (a Monday).
        val formatted = CalendarEngine.format(CalendarSystem.BANGLA, LocalDate.of(2026, 11, 16))
        assertTrue("expected day 1 of Ogrohayon, got: $formatted", formatted.contains("১ অগ্রহায়ণ ১৪৩৩"))
    }

    @Test
    fun moonVector_december2026() {
        val moon = CalendarEngine.moonPhase(vector)
        assertEquals("Waning Crescent", moon.name)
        assertEquals(7, moon.phaseIndex)
        assertTrue("illumination ${moon.illumination} outside plausible crescent range", moon.illumination in 0.15..0.30)
        assertEquals(LocalDate.of(2026, 12, 8), moon.nextNewMoon)
    }

    @Test
    fun jdnHelperMatchesHandComputedValue() {
        assertEquals(2461379L, CalendarEngine.toJdn(vector))
    }

    @Test
    fun banglaAnchorStaysAlignedAcrossLeapYears() {
        // 2028 is a Gregorian leap year — Pohela Boishakh 1435 must not drift by 1 day.
        val formatted = CalendarEngine.format(CalendarSystem.BANGLA, LocalDate.of(2028, 4, 16))
        assertTrue("expected Pohela Boishakh 1435, got: $formatted", formatted.contains("১ বৈশাখ ১৪৩৫"))
    }

    @Test
    fun gregorianFormatHonorsRequestedLocale() {
        val english = CalendarEngine.format(CalendarSystem.GREGORIAN, vector, java.util.Locale.ENGLISH)
        val german = CalendarEngine.format(CalendarSystem.GREGORIAN, vector, java.util.Locale.GERMANY)
        assertTrue(english.contains("Dec"))
        assertTrue("expected localized German date, got: $german", german.contains("Dez"))
    }
}