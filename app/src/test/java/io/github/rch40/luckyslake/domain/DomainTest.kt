package io.github.rch40.luckyslake.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CrossingsTest {
    @Test fun fullKilometresCountWithGpsTolerance() {
        assertEquals(0, Crossings.fromDistance(0.0))
        assertEquals(0, Crossings.fromDistance(800.0))
        assertEquals(1, Crossings.fromDistance(850.0))
        assertEquals(1, Crossings.fromDistance(1000.0))
        assertEquals(1, Crossings.fromDistance(1500.0))
        assertEquals(1, Crossings.fromDistance(1849.0))
        assertEquals(2, Crossings.fromDistance(1850.0))
        assertEquals(2, Crossings.fromDistance(1900.0))
        assertEquals(2, Crossings.fromDistance(2100.0))
    }

    @Test fun overrideWins() {
        val swim = Swim("a", SwimSource.MANUAL, startMillis = 0, endMillis = 0, distanceMeters = 1500.0, crossingsOverride = 3)
        assertEquals(3, swim.crossings)
    }
}

class LakeCaneTest {
    @Test fun centreIsInside() = assertTrue(LakeCane.contains(LakeCane.LATITUDE, LakeCane.LONGITUDE))

    @Test fun downtownOrlandoIsOutside() = assertFalse(LakeCane.contains(28.5384, -81.3789))

    @Test fun routeMostlyAtLakeCounts() {
        val lake = List(8) { LakeCane.LATITUDE + it * 0.0005 to LakeCane.LONGITUDE }
        val strays = List(2) { 28.5384 to -81.3789 }
        assertTrue(LakeCane.routeIsAtLake(lake + strays))
        assertFalse(LakeCane.routeIsAtLake(strays))
        assertFalse(LakeCane.routeIsAtLake(emptyList()))
    }
}

class BadgesTest {
    @Test fun tiers() {
        assertNull(Badges.current(0))
        assertEquals("Wall of Famer", Badges.current(1)?.name)
        assertEquals("White Cap Recipient", Badges.current(25)?.name)
        assertEquals("100K Club Member", Badges.current(149)?.name)
        assertEquals("Lucky's Golden Fish", Badges.current(2500)?.name)
        assertNull(Badges.next(2000))
        assertEquals("Yellow Cap Recipient", Badges.next(120)?.name)
    }
}

class WaterTempTest {
    @Test fun weightsRecentDaysMore() {
        val estimate = WaterTemp.estimateF(listOf(60.0, 80.0))!!
        assertEquals(73.33, estimate, 0.01)
        assertNull(WaterTemp.estimateF(emptyList()))
    }
}

class LeaderboardTest {
    private val today = LocalDate.of(2026, 12, 10)
    private fun swimOn(date: LocalDate, meters: Double) = Swim(
        id = "$date-$meters", source = SwimSource.MANUAL,
        startMillis = date.atTime(7, 0).atZone(LAKE_ZONE).toInstant().toEpochMilli(),
        endMillis = date.atTime(7, 30).atZone(LAKE_ZONE).toInstant().toEpochMilli(),
        distanceMeters = meters,
    )

    @Test fun ranksWithTiesAndPeriods() {
        val swimmers = listOf(
            SwimmerSwims("Ann", false, listOf(swimOn(today, 2000.0), swimOn(today.minusMonths(2), 5000.0))),
            SwimmerSwims("Bo", false, listOf(swimOn(today, 2000.0))),
            SwimmerSwims("You", true, emptyList()),
        )
        val todayRows = Leaderboard.rows(swimmers, LeaderboardPeriod.TODAY, today)
        assertEquals(listOf(1, 1, 3), todayRows.map { it.rank })
        assertEquals("You", todayRows.last().name) // You always appear, even with zero

        val allTime = Leaderboard.rows(swimmers, LeaderboardPeriod.ALL_TIME, today)
        assertEquals("Ann", allTime.first().name)
        assertEquals(7, allTime.first().crossings)
    }
}

class SessionDistanceTest {
    @Test fun ignoresLongBackgroundRecordsFromGarmin() {
        // Real Dec 6 data: a 10 min swim at 07:40:24, with Garmin's swim record (632 m),
        // a 3.75 h background record (71,942 m), and a record just after the swim (877 m).
        val start = 0L
        val end = 600_000L
        val samples = listOf(
            DistanceSample(0, 658_000, 632.0),
            DistanceSample(0, 13_499_000, 71_942.0),
            DistanceSample(657_000, 976_000, 877.0),
        )
        assertEquals(632.0, SessionDistance.fromSamples(start, end, samples)!!, 0.001)
    }

    @Test fun nullWhenNothingFitsSoCallerFallsBack() {
        assertNull(SessionDistance.fromSamples(0, 600_000, listOf(DistanceSample(0, 13_499_000, 71_942.0))))
    }
}

class PolylineTest {
    @Test fun decodesGoogleExample() {
        val points = Polyline.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, points.size)
        assertEquals(38.5, points[0].first, 1e-6)
        assertEquals(-120.2, points[0].second, 1e-6)
        assertEquals(43.252, points[2].first, 1e-6)
        assertEquals(-126.453, points[2].second, 1e-6)
    }
}

class ImportMergeTest {
    private fun swim(id: String, source: SwimSource, start: Long, meters: Double = 2000.0, confirmed: Boolean = true) =
        Swim(id, source, externalId = "$source:$id", startMillis = start, endMillis = start + 1_800_000,
            distanceMeters = meters, locationConfirmed = confirmed)

    @Test fun sameSwimFromGarminAndStravaIsKeptOnceAndGetsConfirmed() {
        val fromHealthConnect = swim("hc1", SwimSource.HEALTH_CONNECT, start = 1_000_000, confirmed = false)
        val fromStrava = swim("s1", SwimSource.STRAVA, start = 1_060_000)
        val result = ImportMerge.merge(listOf(fromHealthConnect), listOf(fromStrava))
        assertEquals(0, result.added)
        assertEquals(1, result.swims.size)
        assertTrue(result.swims.single().locationConfirmed)
    }

    @Test fun differentSwimsAreBothAdded() {
        val result = ImportMerge.merge(emptyList(), listOf(
            swim("a", SwimSource.STRAVA, start = 0),
            swim("b", SwimSource.STRAVA, start = 86_400_000),
        ))
        assertEquals(2, result.added)
    }

    @Test fun deletedSwimStaysDeletedAndBlocksItsTwin() {
        val deleted = swim("hc1", SwimSource.HEALTH_CONNECT, start = 0).copy(deleted = true)
        val result = ImportMerge.merge(listOf(deleted), listOf(
            swim("hc1", SwimSource.HEALTH_CONNECT, start = 0),
            swim("s1", SwimSource.STRAVA, start = 30_000),
        ))
        assertEquals(0, result.added)
        assertTrue(result.swims.single().deleted)
    }

    @Test fun refreshUpdatesUneditedImportsOnly() {
        val plain = swim("a", SwimSource.HEALTH_CONNECT, start = 0, meters = 3506.0)
        val edited = swim("b", SwimSource.HEALTH_CONNECT, start = 86_400_000, meters = 3000.0).copy(edited = true)
        val result = ImportMerge.merge(listOf(plain, edited), listOf(
            plain.copy(distanceMeters = 632.0),
            edited.copy(distanceMeters = 1.0, edited = false),
        ))
        assertEquals(632.0, result.swims.first { it.id == "a" }.distanceMeters, 0.0)
        assertEquals(3000.0, result.swims.first { it.id == "b" }.distanceMeters, 0.0)
    }
}
