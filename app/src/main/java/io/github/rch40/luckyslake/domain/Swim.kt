package io.github.rch40.luckyslake.domain

import kotlinx.serialization.Serializable

/** Where a swim came from. */
@Serializable
enum class SwimSource { MANUAL, HEALTH_CONNECT, STRAVA }

@Serializable
enum class Stroke(val label: String) {
    FREESTYLE("Freestyle"),
    BREASTSTROKE("Breaststroke"),
    BACKSTROKE("Backstroke"),
    BUTTERFLY("Butterfly"),
    MIXED("Mixed"),
}

/**
 * One swim at Lake Cane.
 *
 * Times are epoch milliseconds so the model stays plain Kotlin and easy to serialize.
 * [crossingsOverride] lets the swimmer correct the count when GPS or distance data is wrong,
 * the same way the iOS app allows.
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
    val stroke: Stroke = Stroke.FREESTYLE,
    val notes: String = "",
    val weatherSummary: String = "",
    val crossingsOverride: Int? = null,
    val edited: Boolean = false,
    /** Deleted imports are kept as tombstones so a refresh doesn't bring them back. */
    val deleted: Boolean = false,
    /** False when the source had no GPS route, so we couldn't confirm it was at Lake Cane. */
    val locationConfirmed: Boolean = true,
    /** What the source sent, shown in the editor to help debug imports. */
    val diagnostics: String = "",
) {
    val crossings: Int get() = crossingsOverride ?: Crossings.fromDistance(distanceMeters)
    val durationMillis: Long get() = (endMillis - startMillis).coerceAtLeast(0)
}
