package io.github.rch40.luckyslake.data

import io.github.rch40.luckyslake.domain.Health
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Stroke
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import io.github.rch40.luckyslake.domain.SwimmerSwims
import io.github.rch40.luckyslake.domain.WaterQuality
import io.github.rch40.luckyslake.domain.Weather
import java.time.LocalDate
import kotlin.random.Random

/**
 * Made-up swimmers so the leaderboard and "All logs" have something to show before the app
 * connects to the Lucky's backend. Names are fictional, and a fixed seed keeps the data stable.
 */
object SampleSwimmers {
    private val names = listOf(
        "Morning Mo", "Dawn Patrol Dee", "Buoy Bill", "Gator Gail", "Speedy Sam",
        "Steady Stef", "Lap Queen Lou", "Open Water Ollie", "Tri Tina", "Weekend Wes",
        "Sunrise Sue", "Kickboard Kim",
    )

    fun generate(today: LocalDate): List<SwimmerSwims> {
        val rnd = Random(42)
        return names.mapIndexed { index, name ->
            // Earlier names swim more often and have bigger pre-app totals, so the board has a spread.
            val swimsPerWeek = (6 - index / 2).coerceAtLeast(1)
            val secondsPerCrossing = 15 * 60 + rnd.nextInt(10 * 60)
            val swims = (0 until 180).flatMap { daysAgo ->
                if (rnd.nextInt(7) >= swimsPerWeek) return@flatMap emptyList()
                val day = today.minusDays(daysAgo.toLong())
                val crossings = 1 + rnd.nextInt(if (index < 3) 4 else 2)
                val start = day.atTime(6 + rnd.nextInt(3), rnd.nextInt(60)).atZone(LAKE_ZONE)
                val seconds = crossings * (secondsPerCrossing + rnd.nextInt(120)).toLong()
                listOf(
                    Swim(
                        id = "sample-$index-$daysAgo",
                        source = SwimSource.MANUAL,
                        startMillis = start.toInstant().toEpochMilli(),
                        endMillis = start.plusSeconds(seconds).toInstant().toEpochMilli(),
                        distanceMeters = crossings * 1000.0,
                        stroke = Stroke.FREE,
                        weather = Weather.entries[rnd.nextInt(3)],
                        waterTempF = 68 + rnd.nextInt(16),
                        health = if (rnd.nextInt(5) == 0) Health.OK else Health.GOOD,
                        waterQuality = WaterQuality.entries[rnd.nextInt(3)],
                    ),
                )
            }
            SwimmerSwims(name, isYou = false, swims = swims, previousCrossings = (12 - index) * 40 + rnd.nextInt(30))
        }
    }
}
