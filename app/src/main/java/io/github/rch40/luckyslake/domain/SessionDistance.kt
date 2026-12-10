package io.github.rch40.luckyslake.domain

/** One distance record from Health Connect, reduced to plain values. */
data class DistanceSample(val startMillis: Long, val endMillis: Long, val meters: Double)

/**
 * Works out a swim's distance from the distance records around it.
 *
 * Garmin Connect writes a swim's own distance record, but also long background records
 * (one seen in testing covered 3.75 hours and 72 km) that overlap the swim. Health Connect's
 * aggregate pro-rates those into the swim's window and inflates it, for example 632 m became 3,506 m.
 * So only records that sit inside the swim's time window count.
 */
object SessionDistance {
    /** Slack for records that start or end a moment outside the session. */
    const val EDGE_TOLERANCE_MILLIS = 90_000L

    fun fromSamples(sessionStart: Long, sessionEnd: Long, samples: List<DistanceSample>): Double? {
        val inside = samples.filter {
            it.startMillis >= sessionStart - EDGE_TOLERANCE_MILLIS &&
                it.endMillis <= sessionEnd + EDGE_TOLERANCE_MILLIS
        }
        return if (inside.isEmpty()) null else inside.sumOf { it.meters }
    }
}
