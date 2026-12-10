package io.github.rch40.luckyslake.domain

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** A reading from the Lake Cane water temperature sensor. */
data class SensorReading(val tempF: Double, val takenAtMillis: Long)

/**
 * Parses messages from the WeatherActive sensor feed that luckyslakeswim.com's widget shows.
 * Each message is "node,MM/dd/yyyy,HH:mm:ss,temperature,flag", e.g. "9504,12/10/2026,17:00:34,74.0,0".
 * Node 9504 is Lake Cane; 9501 to 9503 are the Rosen Aquatic Center pools.
 */
object LakeSensor {
    const val LAKE_CANE_NODE = "9504"
    private val stamp = DateTimeFormatter.ofPattern("M/d/yyyy H:mm:ss")

    fun parseLakeCane(payload: String): SensorReading? {
        val parts = payload.trim().split(",")
        if (parts.size < 4 || parts[0] != LAKE_CANE_NODE) return null
        val temp = parts[3].toDoubleOrNull() ?: return null
        if (temp !in 32.0..110.0) return null // Ignore obviously broken readings.
        val time = runCatching { LocalDateTime.parse("${parts[1]} ${parts[2]}", stamp) }.getOrNull() ?: return null
        return SensorReading(temp, time.atZone(LAKE_ZONE).toInstant().toEpochMilli())
    }

    /** Readings older than this are treated as stale, and the estimate is shown instead. */
    const val MAX_AGE_MILLIS = 6 * 60 * 60 * 1000L
}
