package io.github.rch40.luckyslake.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Where a swim came from. */
@Serializable
enum class SwimSource { MANUAL, HEALTH_CONNECT, STRAVA }

/** Strokes offered by luckysapp.com. SerialNames keep swims saved by earlier versions readable. */
@Serializable
enum class Stroke(val label: String) {
    @SerialName("BACKSTROKE") BACK("Back"),
    @SerialName("BREASTSTROKE") BREAST("Breast"),
    BUTTERFLY("Butterfly"),
    @SerialName("FREESTYLE") FREE("Free"),
    SIDE("Side"),
}

/** The four weather icons on luckysapp.com. */
@Serializable
enum class Weather(val label: String) {
    SUNNY("Sunny"), PARTLY_CLOUDY("Partly cloudy"), RAIN("Rain"), STORM("Storm");

    companion object
}

/** How the swimmer felt: the three faces on luckysapp.com. */
@Serializable
enum class Health(val label: String) { GOOD("Good"), OK("OK"), BAD("Not great") }

/** Water clarity grades used by Lucky's. */
@Serializable
enum class WaterQuality(val label: String) {
    A("(A) over 13 ft"),
    B("(B) 8 to 13 ft"),
    C("(C) 3 to 8 ft"),
    D("(D) under 3 ft"),
}

/**
 * One swim at Lake Cane, with the same fields as a luckysapp.com log.
 *
 * Times are epoch milliseconds. [crossingsOverride] lets the swimmer correct the count
 * when GPS or distance data is wrong. Optional fields are null when not recorded.
 */
@Serializable
data class Swim(
    val id: String,
    val source: SwimSource,
    /** Id of the record in Health Connect or Strava, so re-imports don't duplicate it. */
    val externalId: String? = null,
    val startMillis: Long,
    val endMillis: Long,
    val distanceMeters: Double,
    val stroke: Stroke? = null,
    val weather: Weather? = null,
    val waterTempF: Int? = null,
    val health: Health? = null,
    val waterQuality: WaterQuality? = null,
    val notes: String = "",
    /** Automatic conditions text captured when the swim was logged. */
    val weatherSummary: String = "",
    val crossingsOverride: Int? = null,
    val edited: Boolean = false,
    /** Deleted imports are kept as tombstones so a refresh doesn't bring them back. */
    val deleted: Boolean = false,
    /** False when the source had no GPS route, so we couldn't confirm it was at Lake Cane. */
    val locationConfirmed: Boolean = true,
    /** What the source sent, shown in the editor to help debug imports. */
    val diagnostics: String = "",
    /**
     * Imported swims are suggestions until the swimmer confirms them, and only confirmed swims
     * count. Null (swims saved by older versions) means: manual or edited swims count, imports don't.
     */
    val confirmed: Boolean? = null,
) {
    val isConfirmed: Boolean get() = confirmed ?: (source == SwimSource.MANUAL || edited)

    /** True for an imported swim waiting for the swimmer to confirm or dismiss it. */
    val needsReview: Boolean get() = !deleted && !isConfirmed

    val crossings: Int get() = crossingsOverride ?: Crossings.fromDistance(distanceMeters)
    val durationMillis: Long get() = (endMillis - startMillis).coerceAtLeast(0)
}

/** Maps an Open-Meteo weather code to the closest of the site's four weather icons. */
fun Weather.Companion.fromCode(code: Int): Weather = when {
    WeatherCodes.isThunder(code) -> Weather.STORM
    code in 51..67 || code in 80..82 -> Weather.RAIN
    code <= 1 -> Weather.SUNNY
    else -> Weather.PARTLY_CLOUDY
}
