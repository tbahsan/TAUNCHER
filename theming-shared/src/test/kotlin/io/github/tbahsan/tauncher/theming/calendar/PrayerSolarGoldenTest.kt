package io.github.tbahsan.tauncher.theming.calendar

import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.PrayerMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Golden tests for PrayerSolarEngine and MotionTokens (PROJECT.md §5 & §12 G6):
 * verifies the 2026-12-04 Dhaka sun + Qibla vectors and motion scaling floor.
 */
class PrayerSolarGoldenTest {

    private val vectorDate = LocalDate.of(2026, 12, 4)

    @Test
    fun dhakaSunMatchesVerifiedVector() {
        val dhaka = PrayerSolarEngine.cityById("dhaka")
        val times = PrayerSolarEngine.compute(vectorDate, dhaka)

        // PROJECT.md §5 golden vector: Dhaka 2026-12-04 sunrise ~06:26, sunset ~17:13.
        val sunriseDiffMin = abs(ChronoUnit.MINUTES.between(LocalTime.of(6, 26), times.sunrise))
        val sunsetDiffMin = abs(ChronoUnit.MINUTES.between(LocalTime.of(17, 13), times.maghrib))
        assertTrue("Sunrise ${times.sunrise} too far from 06:26", sunriseDiffMin <= 3)
        assertTrue("Sunset ${times.maghrib} too far from 17:13", sunsetDiffMin <= 3)
        assertTrue("Fajr before sunrise", times.fajr.isBefore(times.sunrise))
        assertTrue("Dhuhr before Asr", times.dhuhr.isBefore(times.asr))
        assertTrue("Asr before Maghrib", times.asr.isBefore(times.maghrib))
        assertTrue("Maghrib before Isha", times.maghrib.isBefore(times.isha))
    }

    @Test
    fun dhakaQiblaMatchesVerifiedVector() {
        val dhaka = PrayerSolarEngine.cityById("dhaka")
        val qibla = PrayerSolarEngine.qibla(dhaka.latitude, dhaka.longitude)
        // PROJECT.md §5 golden vector: Dhaka Qibla ~277° (W).
        assertTrue("Qibla ${qibla.bearingDegrees}° too far from 277°", abs(qibla.bearingDegrees - 277) <= 1)
        assertEquals("W", qibla.cardinal)
    }

    @Test
    fun nextPrayerWrapsAfterIsha() {
        val dhaka = PrayerSolarEngine.cityById("dhaka")
        val times = PrayerSolarEngine.compute(vectorDate, dhaka)
        val (name, _) = PrayerSolarEngine.nextPrayer(times, LocalTime.of(23, 30))
        assertEquals("Fajr", name)
        val (id, _) = PrayerSolarEngine.nextPrayerId(times, LocalTime.of(13, 0))
        assertEquals(PrayerSolarEngine.PrayerId.ASR, id)
    }

    @Test
    fun motionTokensRespectScaleAndReduceMotionFloor() {
        assertEquals(320, MotionTokens.durationMs(MotionTokens.DRAWER_MS, 1.0f, reduceMotion = false))
        assertEquals(160, MotionTokens.durationMs(MotionTokens.DRAWER_MS, 2.0f, reduceMotion = false))
        assertEquals(640, MotionTokens.durationMs(MotionTokens.DRAWER_MS, 0.5f, reduceMotion = false))
        // Accessibility floor: reduce-motion always forces 0 ms.
        assertEquals(0, MotionTokens.durationMs(MotionTokens.DRAWER_MS, 1.0f, reduceMotion = true))
        assertEquals(0, MotionTokens.durationMs(MotionTokens.DRAWER_MS, 0f, reduceMotion = false))
    }

    @Test
    fun ummAlQuraIshaIsNinetyMinutesAfterMaghribAndHanafiAsrIsLater() {
        val makkah = PrayerSolarEngine.cityById("makkah")
        val shafi = PrayerSolarEngine.compute(vectorDate, makkah, PrayerMethod.UMM_AL_QURA, hanafiAsr = false)
        val hanafi = PrayerSolarEngine.compute(vectorDate, makkah, PrayerMethod.UMM_AL_QURA, hanafiAsr = true)
        assertEquals(90L, ChronoUnit.MINUTES.between(shafi.maghrib, shafi.isha))
        assertTrue("Hanafi Asr should be later than standard Asr", hanafi.asr.isAfter(shafi.asr))
    }
}
