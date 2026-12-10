package io.github.rch40.luckyslake.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

val LAKE_ZONE: ZoneId = ZoneId.of("America/New_York")

/** Overall or by day, as on luckysapp.com. */
enum class LeaderboardScope(val label: String) { OVERALL("Overall"), DAILY("Daily") }

/** Ranked by crossings or by time in the water. */
enum class LeaderboardMetric(val label: String) { CROSSINGS("Crossings"), TIME("Time") }

data class SwimmerSwims(
    val name: String,
    val isYou: Boolean,
    val swims: List<Swim>,
    val previousCrossings: Int = 0,
)

/** [value] is crossings, or seconds in the water for [LeaderboardMetric.TIME]. */
data class LeaderboardRow(val rank: Int, val name: String, val isYou: Boolean, val value: Long)

data class DailyBoard(val date: LocalDate, val rows: List<LeaderboardRow>)

object Leaderboard {
    fun overall(swimmers: List<SwimmerSwims>, metric: LeaderboardMetric): List<LeaderboardRow> =
        rank(swimmers.map { s ->
            val swims = s.swims.filter { !it.deleted && it.isConfirmed }
            val value = when (metric) {
                LeaderboardMetric.CROSSINGS -> (s.previousCrossings + swims.sumOf { it.crossings }).toLong()
                LeaderboardMetric.TIME -> swims.sumOf { it.durationMillis } / 1000
            }
            Triple(s.name, s.isYou, value)
        })

    /** One board per day, newest first, for the [days] days up to [today]. Empty days are kept ("no data"). */
    fun daily(swimmers: List<SwimmerSwims>, metric: LeaderboardMetric, today: LocalDate, days: Int = 14): List<DailyBoard> =
        (0 until days).map { offset ->
            val date = today.minusDays(offset.toLong())
            DailyBoard(date, rank(swimmers.map { s ->
                val swims = s.swims.filter { !it.deleted && it.isConfirmed && it.localDate() == date }
                val value = when (metric) {
                    LeaderboardMetric.CROSSINGS -> swims.sumOf { it.crossings }.toLong()
                    LeaderboardMetric.TIME -> swims.sumOf { it.durationMillis } / 1000
                }
                Triple(s.name, s.isYou, value)
            }))
        }

    /** Drops zero rows, sorts high to low, and gives ties the same rank. */
    private fun rank(entries: List<Triple<String, Boolean, Long>>): List<LeaderboardRow> {
        val sorted = entries.filter { it.third > 0 }
            .sortedWith(compareByDescending<Triple<String, Boolean, Long>> { it.third }.thenBy { it.first })
        var rank = 0
        var last = -1L
        return sorted.mapIndexed { index, (name, isYou, value) ->
            if (value != last) {
                rank = index + 1
                last = value
            }
            LeaderboardRow(rank, name, isYou, value)
        }
    }
}

fun Swim.localDate(): LocalDate = Instant.ofEpochMilli(startMillis).atZone(LAKE_ZONE).toLocalDate()
