package io.github.rch40.luckyslake.domain

data class Conditions(
    val airTempF: Double,
    val estimatedWaterTempF: Double,
    val windMph: Double,
    val uvIndex: Double,
    val weatherCode: Int,
    val fetchedAtMillis: Long,
    /** From the Lake Cane sensor, when a fresh reading is available. */
    val sensor: SensorReading? = null,
) {
    /** The measured temperature when there is one, otherwise the estimate. */
    val waterTempF: Double get() = sensor?.tempF ?: estimatedWaterTempF
    val waterTempMeasured: Boolean get() = sensor != null

    val description: String get() = WeatherCodes.describe(weatherCode)
    val rating: SwimRating get() = SwimRating.rate(this)
    val summary: String get() =
        "${airTempF.toInt()}°F air, ${if (waterTempMeasured) "" else "~"}${waterTempF.toInt()}°F water, ${windMph.toInt()} mph wind, $description"
}

enum class SwimRating(val label: String, val detail: String) {
    GREAT("Great", "Calm water and comfortable temperatures."),
    GOOD("Good", "Fine for swimming. Check the wind and sun."),
    CAUTION("Caution", "Choppy, very hot or very cold. Swim with a buddy."),
    NO_SWIM("No swim", "Thunderstorms in the area. Stay out of the water.");

    companion object {
        fun rate(c: Conditions): SwimRating = when {
            WeatherCodes.isThunder(c.weatherCode) -> NO_SWIM
            c.windMph >= 18 || c.waterTempF < 62 || c.waterTempF > 90 -> CAUTION
            c.windMph >= 10 || c.uvIndex >= 8 || c.waterTempF < 70 -> GOOD
            else -> GREAT
        }
    }
}

object WaterTemp {
    /**
     * A shallow Florida lake tracks the recent average air temperature with a lag of several days.
     * This is a rough estimate from the last 7 daily mean air temperatures, weighted toward recent days.
     */
    fun estimateF(dailyMeanAirTempsF: List<Double>): Double? {
        val temps = dailyMeanAirTempsF.filter { !it.isNaN() }.takeLast(7)
        if (temps.isEmpty()) return null
        val weights = temps.indices.map { it + 1.0 }
        return temps.zip(weights).sumOf { (t, w) -> t * w } / weights.sum()
    }
}

object WeatherCodes {
    fun isThunder(code: Int) = code in 95..99

    /** WMO weather interpretation codes as used by Open-Meteo. */
    fun describe(code: Int): String = when (code) {
        0 -> "clear"
        1, 2 -> "partly cloudy"
        3 -> "overcast"
        45, 48 -> "fog"
        in 51..57 -> "drizzle"
        in 61..67, in 80..82 -> "rain"
        in 71..77, 85, 86 -> "snow"
        in 95..99 -> "thunderstorms"
        else -> "unknown"
    }
}
