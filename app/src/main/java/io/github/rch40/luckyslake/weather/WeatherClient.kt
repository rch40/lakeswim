package io.github.rch40.luckyslake.weather

import io.github.rch40.luckyslake.domain.Conditions
import io.github.rch40.luckyslake.domain.LakeCane
import io.github.rch40.luckyslake.domain.WaterTemp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Current conditions at Lake Cane from Open-Meteo (https://open-meteo.com), which needs no API key.
 * Open-Meteo's free tier is for non-commercial use; a published app may need their paid plan.
 */
class WeatherClient {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(): Conditions = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${LakeCane.LATITUDE}&longitude=${LakeCane.LONGITUDE}" +
                "&current=temperature_2m,wind_speed_10m,weather_code" +
                "&hourly=uv_index&daily=temperature_2m_mean" +
                "&past_days=7&forecast_days=1" +
                "&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=America%2FNew_York",
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        try {
            if (conn.responseCode != 200) error("Weather service returned ${conn.responseCode}")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parse(json.decodeFromString(OpenMeteoResponse.serializer(), body))
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(r: OpenMeteoResponse): Conditions {
        // Hourly times are local ("2026-12-10T10:00"); pick the hour matching the current reading.
        val currentHour = LocalDateTime.parse(r.current.time).truncatedTo(ChronoUnit.HOURS).toString()
        val uvIndex = r.hourly.time.indexOfFirst { it.startsWith(currentHour) }
            .takeIf { it >= 0 }?.let { r.hourly.uvIndex.getOrNull(it) } ?: 0.0
        // Past days only, so today's partial mean doesn't skew it.
        val pastMeans = r.daily.temperatureMean.dropLast(1).filterNotNull()
        val water = WaterTemp.estimateF(pastMeans) ?: r.current.temperature
        return Conditions(
            airTempF = r.current.temperature,
            estimatedWaterTempF = water,
            windMph = r.current.windSpeed,
            uvIndex = uvIndex,
            weatherCode = r.current.weatherCode,
            fetchedAtMillis = System.currentTimeMillis(),
        )
    }
}

@Serializable
private data class OpenMeteoResponse(val current: Current, val hourly: Hourly, val daily: Daily)

@Serializable
private data class Current(
    val time: String,
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("wind_speed_10m") val windSpeed: Double,
    @SerialName("weather_code") val weatherCode: Int,
)

@Serializable
private data class Hourly(val time: List<String>, @SerialName("uv_index") val uvIndex: List<Double?>)

@Serializable
private data class Daily(@SerialName("temperature_2m_mean") val temperatureMean: List<Double?>)
