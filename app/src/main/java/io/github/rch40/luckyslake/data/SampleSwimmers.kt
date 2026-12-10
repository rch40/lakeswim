package io.github.rch40.luckyslake.data

import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import io.github.rch40.luckyslake.domain.SwimmerSwims
import java.time.LocalDate
import kotlin.random.Random

/**
 * Made-up swimmers so the leaderboard has something to show before there is a shared backend.
 * Names are fictional. The data is generated from a fixed seed so it looks the same every launch.
 */
object SampleSwimmers {
    private val names = listOf(
        "Morning Mo", "Dawn Patrol Dee", "Buoy Bill", "Gator Gail", "Speedy Sam",
        "Steady Stef", "Lap Queen Lou", "Open Water Ollie", "Tri Tina", "Weekend Wes",
    )

    fun generate(today: LocalDate): List<SwimmerSwims> {
        val rnd = Random(42)
        return names.mapIndexed { index, name ->
            // Earlier names swim more often, so the board has a clear spread.
            val swimsPerWeek = (6 - index / 2).coerceAtLeast(1)
            val swims = (0 until 120).flatMap { daysAgo ->
                val day = today.minusDays(daysAgo.toLong())
                if (rnd.nextInt(7) < swimsPerWeek) {
                    val start = day.atTime(6 + rnd.nextInt(3), rnd.nextInt(60)).atZone(LAKE_ZONE)
                    val meters = 1000.0 * (1 + rnd.nextInt(4)) + rnd.nextInt(400)
                    val minutes = (meters / 1000.0 * (18 + rnd.nextInt(10))).toLong()
                    listOf(
                        Swim(
                            id = "sample-$index-$daysAgo",
                            source = SwimSource.MANUAL,
                            startMillis = start.toInstant().toEpochMilli(),
                            endMillis = start.plusMinutes(minutes).toInstant().toEpochMilli(),
                            distanceMeters = meters,
                        ),
                    )
                } else emptyList()
            }
            SwimmerSwims(name, isYou = false, swims = swims)
        }
    }
}
