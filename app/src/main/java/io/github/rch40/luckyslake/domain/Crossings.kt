package io.github.rch40.luckyslake.domain

import kotlin.math.floor

/**
 * Lake Cane is about 1 km long, and only full crossings count.
 * Watch GPS tends to read a little short in open water, so a crossing counts once the
 * distance is within [GPS_TOLERANCE_METERS] of the next full kilometre:
 * 1,500 m is 1 crossing, 1,850 m and 1,900 m are 2, and 2,100 m is 2.
 */
object Crossings {
    const val CROSSING_METERS = 1000.0
    const val GPS_TOLERANCE_METERS = 150.0

    fun fromDistance(distanceMeters: Double): Int {
        if (distanceMeters.isNaN() || distanceMeters <= 0.0) return 0
        // The extra 0.01 m absorbs float noise right at the boundary.
        return floor((distanceMeters + GPS_TOLERANCE_METERS + 0.01) / CROSSING_METERS).toInt()
    }
}
