package io.github.rch40.luckyslake.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Geofence for Lake Cane (Lake Cain), Orlando, FL. */
object LakeCane {
    // Lake centre from the Orange County Water Atlas.
    const val LATITUDE = 28.48514
    const val LONGITUDE = -81.47255

    /** The lake is roughly 1 km long, so 800 m from the centre covers the whole shore and the start beach. */
    const val RADIUS_METERS = 800.0

    fun contains(latitude: Double, longitude: Double): Boolean =
        distanceMeters(latitude, longitude, LATITUDE, LONGITUDE) <= RADIUS_METERS

    /** True when most of the route's points are in the geofence, which tolerates a few bad GPS fixes. */
    fun routeIsAtLake(points: List<Pair<Double, Double>>): Boolean {
        if (points.isEmpty()) return false
        val inside = points.count { (lat, lon) -> contains(lat, lon) }
        return inside * 2 >= points.size
    }

    /** Haversine distance in metres. */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}
