package io.github.rch40.luckyslake.domain

import kotlin.math.floor

/**
 * Lake Cane is about 1 km long, and only full crossings count.
 * So a crossing is each whole 1,000 m swum: 1,500 m is 1, 2,100 m is 2.
 */
object Crossings {
    const val CROSSING_METERS = 1000.0

    fun fromDistance(distanceMeters: Double): Int {
        if (distanceMeters.isNaN() || distanceMeters <= 0.0) return 0
        // Small epsilon so 999.9999 m from float math in a 1 km swim still counts.
        return floor((distanceMeters + 0.01) / CROSSING_METERS).toInt()
    }
}
