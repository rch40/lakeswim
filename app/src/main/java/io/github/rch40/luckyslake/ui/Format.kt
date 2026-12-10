package io.github.rch40.luckyslake.ui

import io.github.rch40.luckyslake.domain.LAKE_ZONE
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTime = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a", Locale.US)

fun formatStart(millis: Long): String = dateTime.format(Instant.ofEpochMilli(millis).atZone(LAKE_ZONE))

fun formatDuration(millis: Long): String {
    val totalMinutes = millis / 60_000
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

fun formatDistance(meters: Double): String = String.format(Locale.US, "%,.0f m", meters)

/** Pace per 100 m, the usual swim pace unit. */
fun formatPace(durationMillis: Long, meters: Double): String {
    if (meters <= 0 || durationMillis <= 0) return "–"
    val secPer100 = (durationMillis / 1000.0) / (meters / 100.0)
    return String.format(Locale.US, "%d:%02d /100m", (secPer100 / 60).toInt(), (secPer100 % 60).toInt())
}
