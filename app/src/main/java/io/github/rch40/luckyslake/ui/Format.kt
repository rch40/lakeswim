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

/** Minutes and seconds, like the site's "37:00". */
fun formatClock(totalSeconds: Long): String =
    if (totalSeconds <= 0) "–" else String.format(Locale.US, "%d:%02d", totalSeconds / 60, totalSeconds % 60)

/** Longer totals for the time leaderboard, e.g. "41h 05m". */
fun formatHours(totalSeconds: Long): String =
    String.format(Locale.US, "%dh %02dm", totalSeconds / 3600, (totalSeconds % 3600) / 60)

private val shortDate = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val dayHeader = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)

fun formatDate(date: java.time.LocalDate): String = shortDate.format(date).uppercase(Locale.US)
fun formatDayHeader(date: java.time.LocalDate): String = dayHeader.format(date).uppercase(Locale.US)

private val clockTime = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

fun formatTime(millis: Long): String = clockTime.format(Instant.ofEpochMilli(millis).atZone(LAKE_ZONE))
