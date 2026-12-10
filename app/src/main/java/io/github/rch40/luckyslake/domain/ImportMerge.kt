package io.github.rch40.luckyslake.domain

import kotlin.math.abs

/**
 * Merges freshly imported swims into the saved list.
 *
 * - Known imports (same externalId) get their distance and times refreshed, unless edited or deleted.
 * - The same swim often arrives twice, e.g. from Garmin through Health Connect and through Strava.
 *   A new import that starts within [SAME_SWIM_WINDOW_MILLIS] of a swim already saved (any source,
 *   deleted ones included) is treated as a duplicate. If the duplicate has GPS confirming Lake Cane,
 *   the saved swim is marked as confirmed.
 */
object ImportMerge {
    const val SAME_SWIM_WINDOW_MILLIS = 10 * 60_000L

    data class Result(val swims: List<Swim>, val added: Int)

    fun merge(saved: List<Swim>, imported: List<Swim>): Result {
        val byExternalId = imported.filter { it.externalId != null }.associateBy { it.externalId }
        var result = saved.map { s ->
            val update = s.externalId?.let(byExternalId::get)
            if (update == null || s.edited || s.deleted) s
            else s.copy(
                startMillis = update.startMillis,
                endMillis = update.endMillis,
                distanceMeters = update.distanceMeters,
                locationConfirmed = s.locationConfirmed || update.locationConfirmed,
                diagnostics = update.diagnostics,
            )
        }
        val known = saved.mapNotNull { it.externalId }.toSet()
        var added = 0
        for (fresh in byExternalId.values.filter { it.externalId !in known }.sortedBy { it.startMillis }) {
            val twin = result.firstOrNull { abs(it.startMillis - fresh.startMillis) <= SAME_SWIM_WINDOW_MILLIS }
            if (twin == null) {
                result = result + fresh
                added++
            } else if (fresh.locationConfirmed && !twin.locationConfirmed) {
                result = result.map { if (it.id == twin.id) it.copy(locationConfirmed = true) else it }
            }
        }
        return Result(result, added)
    }
}
