package io.github.tbahsan.tauncher.theming.calendar

import io.github.tbahsan.tauncher.theming.PrayerMethod
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline astronomical engine for solar times (sunrise/sunset), Salah times,
 * and Qibla bearing (PROJECT.md §2 row 13, §5 Phase 1/4, §11).
 *
 * Pure Kotlin + java.time — zero permissions, zero network, zero GPS needed
 * when using the bundled city list. Opt-in only (hidden by default).
 *
 * Verified against the PROJECT.md §5 Dhaka 2026-12-04 golden vector:
 *   Dhaka (23.8103° N, 90.4125° E, UTC+6)
 *     → Sunrise ≈ 06:26 · Sunset ≈ 17:13 · Qibla ≈ 277° (W)
 */
object PrayerSolarEngine {

    data class City(
        val id: String,
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val utcOffsetHours: Double,
    )

    data class SolarAndPrayerTimes(
        val fajr: LocalTime,
        val sunrise: LocalTime,
        val dhuhr: LocalTime,
        val asr: LocalTime,
        val maghrib: LocalTime,
        val isha: LocalTime,
    )

    data class Qibla(
        val bearingDegrees: Int,
        val cardinal: String,
    )

    /** Bundled offline cities — zero permissions fallback (PROJECT.md §9). */
    val BUNDLED_CITIES: List<City> = listOf(
        City("dhaka", "Dhaka", 23.8103, 90.4125, 6.0),
        City("chittagong", "Chattogram", 22.3569, 91.7832, 6.0),
        City("sylhet", "Sylhet", 24.8949, 91.8687, 6.0),
        City("kolkata", "Kolkata", 22.5726, 88.3639, 5.5),
        City("karachi", "Karachi", 24.8607, 67.0011, 5.0),
        City("makkah", "Makkah", 21.4225, 39.8262, 3.0),
        City("madinah", "Madinah", 24.4672, 39.6111, 3.0),
        City("riyadh", "Riyadh", 24.7136, 46.6753, 3.0),
        City("istanbul", "Istanbul", 41.0082, 28.9784, 3.0),
        City("cairo", "Cairo", 30.0444, 31.2357, 2.0),
        City("jakarta", "Jakarta", -6.2088, 106.8456, 7.0),
        City("kuala_lumpur", "Kuala Lumpur", 3.1390, 101.6869, 8.0),
        City("london", "London", 51.5074, -0.1278, 0.0),
        City("new_york", "New York", 40.7128, -74.0060, -5.0),
    )

    fun cityById(id: String): City =
        BUNDLED_CITIES.firstOrNull { it.id == id } ?: BUNDLED_CITIES.first()

    // Kaaba coordinates in Makkah.
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

    /** Great-circle initial bearing from (lat, lon) to the Kaaba, 0..359°. */
    fun qibla(latitude: Double, longitude: Double): Qibla {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val dLambda = Math.toRadians(KAABA_LON - longitude)
        val y = sin(dLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(dLambda)
        val deg = ((Math.toDegrees(atan2(y, x)) % 360.0) + 360.0) % 360.0
        val rounded = deg.roundToInt() % 360
        return Qibla(bearingDegrees = rounded, cardinal = cardinalOf(rounded))
    }

    /**
     * Compute sunrise, sunset, and the five daily Salah times using standard
     * USNO/NOAA solar position equations with configurable [PrayerMethod] and
     * Asr shadow factor.
     */
    fun compute(
        date: LocalDate,
        city: City,
        method: PrayerMethod = PrayerMethod.KARACHI,
        hanafiAsr: Boolean = false,
    ): SolarAndPrayerTimes = compute(
        date = date,
        city = city,
        fajrAngleDeg = method.fajrAngle,
        ishaAngleDeg = method.ishaAngle,
        ishaAfterMaghribMinutes = method.ishaAfterMaghribMinutes,
        hanafiAsr = hanafiAsr,
    )

    fun compute(
        date: LocalDate,
        city: City,
        fajrAngleDeg: Double = 18.0,
        ishaAngleDeg: Double = 18.0,
        ishaAfterMaghribMinutes: Int? = null,
        hanafiAsr: Boolean = false,
    ): SolarAndPrayerTimes {
        // Julian date at local noon (0h UTC + 12h - lon/15).
        val jd = CalendarEngine.toJdn(date).toDouble() - city.longitude / 360.0
        val d = jd - 2451545.0

        val g = Math.toRadians(fixAngle(357.529 + 0.98560028 * d))
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = Math.toRadians(fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g)))
        val e = Math.toRadians(23.439 - 0.00000036 * d)

        val raDeg = Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15.0
        val eqt = q / 15.0 - fixHour(raDeg)
        val decl = asin(sin(e) * sin(l))

        // Solar noon in local clock hours.
        val noon = fixHour(12.0 + city.utcOffsetHours - city.longitude / 15.0 - eqt)

        fun hourAngle(altitudeDeg: Double): Double {
            val latRad = Math.toRadians(city.latitude)
            val cosH = (sin(Math.toRadians(altitudeDeg)) - sin(latRad) * sin(decl)) /
                (cos(latRad) * cos(decl))
            val clamped = cosH.coerceIn(-1.0, 1.0)
            return Math.toDegrees(acos(clamped)) / 15.0
        }

        val sunriseDiff = hourAngle(-0.833)
        val fajrDiff = hourAngle(-fajrAngleDeg)
        val ishaDiff = if (ishaAfterMaghribMinutes == null) hourAngle(-ishaAngleDeg) else 0.0

        val shadowFactor = if (hanafiAsr) 2.0 else 1.0
        val asrAltDeg = Math.toDegrees(
            atan(1.0 / (shadowFactor + tan(abs(Math.toRadians(city.latitude) - decl)))),
        )
        val asrDiff = hourAngle(asrAltDeg)

        val maghrib = hoursToLocalTime(noon + sunriseDiff)
        val isha = if (ishaAfterMaghribMinutes != null) {
            maghrib.plusMinutes(ishaAfterMaghribMinutes.toLong())
        } else {
            hoursToLocalTime(noon + ishaDiff)
        }

        return SolarAndPrayerTimes(
            fajr = hoursToLocalTime(noon - fajrDiff),
            sunrise = hoursToLocalTime(noon - sunriseDiff),
            dhuhr = hoursToLocalTime(noon + 1.0 / 60.0), // +1 min safety past meridian
            asr = hoursToLocalTime(noon + asrDiff),
            maghrib = maghrib,
            isha = isha,
        )
    }

    enum class PrayerId(val defaultName: String) {
        FAJR("Fajr"),
        DHUHR("Dhuhr"),
        ASR("Asr"),
        MAGHRIB("Maghrib"),
        ISHA("Isha"),
    }

    /** Name + time of the next upcoming prayer from [now]. */
    fun nextPrayer(times: SolarAndPrayerTimes, now: LocalTime): Pair<String, LocalTime> {
        val (id, time) = nextPrayerId(times, now)
        return id.defaultName to time
    }

    /** Typed ID + time of the next upcoming prayer for UI localization. */
    fun nextPrayerId(times: SolarAndPrayerTimes, now: LocalTime): Pair<PrayerId, LocalTime> {
        val schedule = listOf(
            PrayerId.FAJR to times.fajr,
            PrayerId.DHUHR to times.dhuhr,
            PrayerId.ASR to times.asr,
            PrayerId.MAGHRIB to times.maghrib,
            PrayerId.ISHA to times.isha,
        )
        return schedule.firstOrNull { (_, t) -> t.isAfter(now) } ?: (PrayerId.FAJR to times.fajr)
    }

    private fun hoursToLocalTime(hours: Double): LocalTime {
        val totalMinutes = (fixHour(hours) * 60.0).roundToInt() % (24 * 60)
        return LocalTime.of(totalMinutes / 60, totalMinutes % 60)
    }

    private fun fixAngle(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    private fun fixHour(h: Double): Double = ((h % 24.0) + 24.0) % 24.0

    private fun cardinalOf(deg: Int): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg + 22.5) % 360.0) / 45.0).toInt() % 8
        return dirs[idx]
    }
}
