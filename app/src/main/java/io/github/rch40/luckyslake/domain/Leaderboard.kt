package io.github.rch40.luckyslake.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

val LAKE_ZONE: ZoneId = ZoneId.of("America/New_York")

enum class LeaderboardPeriod(val label: String) { TODAY("Today"), MONTH("This month"), ALL_TIME("All time") }

data class SwimmerSwims(val name: String, val isYou: Boolean, val swims: List<Swim>)

data class LeaderboardRow(val rank: Int, val name: String, val isYou: Boolean, val crossings: Int, val swims: Int)

object Leaderboard {
    fun rows(swimmers: List<SwimmerSwims>, period: LeaderboardPeriod, today: LocalDate): List<LeaderboardRow> {
        val totals = swimmers.map { s ->
            val inPeriod = s.swims.filter { !it.deleted && inPeriod(it, period, today) }
            Triple(s, inPeriod.sumOf { it.crossings }, inPeriod.size)
        }.filter { it.second > 0 || it.first.isYou }
            .sortedWith(compareByDescending<Triple<SwimmerSwims, Int, Int>> { it.second }.thenBy { it.first.name })

        // Standard competition ranking: ties share a rank.
        var rank = 0
        var lastCrossings = -1
        return totals.mapIndexed { index, (swimmer, crossings, count) ->
            if (crossings != lastCrossings) {
                rank = index + 1
                lastCrossings = crossings
            }
            LeaderboardRow(rank, swimmer.name, swimmer.isYou, crossings, count)
        }
    }

    private fun inPeriod(swim: Swim, period: LeaderboardPeriod, today: LocalDate): Boolean {
        val day = Instant.ofEpochMilli(swim.startMillis).atZone(LAKE_ZONE).toLocalDate()
        return when (period) {
            LeaderboardPeriod.TODAY -> day == today
            LeaderboardPeriod.MONTH -> day.year == today.year && day.month == today.month
            LeaderboardPeriod.ALL_TIME -> true
        }
    }
}
