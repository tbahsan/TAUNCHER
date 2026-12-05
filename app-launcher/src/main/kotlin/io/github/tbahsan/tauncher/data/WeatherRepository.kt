package io.github.tbahsan.tauncher.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class HourlyForecastItem(val hourLabel: String, val tempC: Int, val code: Int)
data class DailyForecastItem(val dayLabel: String, val minC: Int, val maxC: Int, val code: Int)

data class WeatherSnapshot(
    val cityName: String,
    val currentTempC: Int,
    val weatherCode: Int,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val fetchedAtEpochMs: Long,
)

/**
 * Open-Meteo zero-API-key weather repository (PROJECT.md §12 G5).
 * Fetches ONLY when a Weather widget is actively placed, respects a 30-min cache,
 * and falls back cleanly to local cached data when offline.
 */
object WeatherRepository {

    private const val CACHE_FILE = "weather_cache.json"
    private const val REFRESH_MIN_MS = 30 * 60 * 1000L

    fun loadCached(context: Context): WeatherSnapshot? = runCatching {
        val f = File(context.filesDir, CACHE_FILE)
        if (!f.exists()) return null
        parseJson(f.readText(), fetchedAtOverride = f.lastModified())
    }.getOrNull()

    fun fetchIfStale(context: Context, cityName: String, lat: Double, lon: Double): WeatherSnapshot? {
        val cached = loadCached(context)
        val now = System.currentTimeMillis()
        if (cached != null && cached.cityName == cityName && (now - cached.fetchedAtEpochMs) < REFRESH_MIN_MS) {
            return cached
        }
        return runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code" +
                    "&hourly=temperature_2m,weather_code&forecast_hours=8" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=5" +
                    "&timezone=auto",
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return cached
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val wrapper = JSONObject(body).apply { put("_city", cityName) }
            File(context.filesDir, CACHE_FILE).writeText(wrapper.toString())
            parseJson(wrapper.toString(), fetchedAtOverride = now)
        }.getOrDefault(cached)
    }

    private fun parseJson(raw: String, fetchedAtOverride: Long): WeatherSnapshot {
        val root = JSONObject(raw)
        val city = root.optString("_city", "Local")
        val cur = root.getJSONObject("current")
        val curTemp = cur.optDouble("temperature_2m", 0.0).toInt()
        val curCode = cur.optInt("weather_code", 0)

        val hourlyObj = root.getJSONObject("hourly")
        val hTimes = hourlyObj.getJSONArray("time")
        val hTemps = hourlyObj.getJSONArray("temperature_2m")
        val hCodes = hourlyObj.getJSONArray("weather_code")
        val hourly = buildList {
            for (i in 0 until minOf(4, hTimes.length())) {
                val tStr = hTimes.getString(i)
                val hh = tStr.substringAfter('T', "00:00").take(5)
                add(HourlyForecastItem(if (i == 0) "Now" else hh, hTemps.getDouble(i).toInt(), hCodes.getInt(i)))
            }
        }

        val dailyObj = root.getJSONObject("daily")
        val dTimes = dailyObj.getJSONArray("time")
        val dMax = dailyObj.getJSONArray("temperature_2m_max")
        val dMin = dailyObj.getJSONArray("temperature_2m_min")
        val dCodes = dailyObj.getJSONArray("weather_code")
        val daily = buildList {
            for (i in 0 until minOf(5, dTimes.length())) {
                val label = if (i == 0) "Today" else dTimes.getString(i).takeLast(5)
                add(DailyForecastItem(label, dMin.getDouble(i).toInt(), dMax.getDouble(i).toInt(), dCodes.getInt(i)))
            }
        }

        return WeatherSnapshot(city, curTemp, curCode, hourly, daily, fetchedAtOverride)
    }

    fun conditionLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Storm"
        else -> "Fair"
    }
}
