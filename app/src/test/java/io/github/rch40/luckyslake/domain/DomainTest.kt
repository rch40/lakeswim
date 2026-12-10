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
    private fun swimOn(date: LocalDate, crossings: Int, minutes: Long = 20L * crossings) = Swim(
        id = "$date-$crossings", source = SwimSource.MANUAL,
        startMillis = date.atTime(7, 0).atZone(LAKE_ZONE).toInstant().toEpochMilli(),
        endMillis = date.atTime(7, 0).plusMinutes(minutes).atZone(LAKE_ZONE).toInstant().toEpochMilli(),
        distanceMeters = crossings * 1000.0,
    )

    private val swimmers = listOf(
        SwimmerSwims("Ann", false, listOf(swimOn(today, 2), swimOn(today.minusMonths(2), 5)), previousCrossings = 10),
        SwimmerSwims("Bo", false, listOf(swimOn(today, 2, minutes = 60))),
        SwimmerSwims("You", true, emptyList()),
    )

    @Test fun overallCrossingsIncludesPreviousAndSkipsZero() {
        val rows = Leaderboard.overall(swimmers, LeaderboardMetric.CROSSINGS)
        assertEquals(listOf("Ann" to 17L, "Bo" to 2L), rows.map { it.name to it.value })
    }

    @Test fun overallTimeRanksByTimeInWater() {
        val rows = Leaderboard.overall(swimmers, LeaderboardMetric.TIME)
        assertEquals("Ann", rows.first().name) // 40 + 100 min beats 60 min
        assertEquals(3600L, rows.last().value)
    }

    @Test fun dailyGroupsByDayWithTiesAndEmptyDays() {
        val days = Leaderboard.daily(swimmers, LeaderboardMetric.CROSSINGS, today, days = 3)
        assertEquals(today, days.first().date)
        assertEquals(listOf(1, 1), days.first().rows.map { it.rank })
        assertTrue(days[1].rows.isEmpty())
    }
}

class StatsTest {
    @Test fun activeFor() {
        val today = LocalDate.of(2026, 12, 10)
        assertEquals("1 YRS 4 MO", Stats.activeFor(LocalDate.of(2025, 8, 1), today))
        assertEquals("3 MO", Stats.activeFor(LocalDate.of(2026, 9, 1), today))
        assertEquals("5 DAYS", Stats.activeFor(LocalDate.of(2026, 12, 5), today))
        assertEquals("–", Stats.activeFor(null, today))
    }

    @Test fun totalAddsPreviousCrossings() {
        val swim = Swim("a", SwimSource.MANUAL, startMillis = 0, endMillis = 0, distanceMeters = 2000.0)
        assertEquals(12, Stats.totalCrossings(Profile(previousCrossings = 10), listOf(swim, swim.copy(id = "b", deleted = true))))
    }

    @Test fun weatherFromCode() {
        assertEquals(Weather.SUNNY, Weather.fromCode(0))
        assertEquals(Weather.PARTLY_CLOUDY, Weather.fromCode(3))
        assertEquals(Weather.RAIN, Weather.fromCode(63))
        assertEquals(Weather.STORM, Weather.fromCode(95))
    }

    @Test fun oldSavedSwimsStillLoad() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val old = """[{"id":"a","source":"MANUAL","startMillis":0,"endMillis":0,"distanceMeters":1000.0,"stroke":"FREESTYLE"},
            {"id":"b","source":"MANUAL","startMillis":0,"endMillis":0,"distanceMeters":1000.0,"stroke":"MIXED"}]"""
        val swims = json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Swim.serializer()), old)
        assertEquals(Stroke.FREE, swims[0].stroke)
        assertNull(swims[1].stroke)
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

class ConfirmationTest {
    private val manual = Swim("m", SwimSource.MANUAL, startMillis = 0, endMillis = 0, distanceMeters = 2000.0)
    private val imported = Swim("i", SwimSource.STRAVA, externalId = "strava:1", startMillis = 0, endMillis = 0,
        distanceMeters = 3000.0, confirmed = false)

    @Test fun importsOnlyCountOnceConfirmed() {
        assertTrue(imported.needsReview)
        assertEquals(2, Stats.totalCrossings(Profile(), listOf(manual, imported)))
        assertEquals(5, Stats.totalCrossings(Profile(), listOf(manual, imported.copy(confirmed = true))))
        val board = Leaderboard.overall(listOf(SwimmerSwims("You", true, listOf(manual, imported))), LeaderboardMetric.CROSSINGS)
        assertEquals(2L, board.single().value)
    }

    @Test fun olderSavedSwimsKeepWorking() {
        // Saved before the confirmed field existed: manual and edited swims count, plain imports wait for review.
        assertTrue(manual.isConfirmed)
        assertFalse(imported.copy(confirmed = null).isConfirmed)
        assertTrue(imported.copy(confirmed = null, edited = true).isConfirmed)
        assertFalse(imported.copy(deleted = true).needsReview)
    }

    @Test fun refreshKeepsConfirmation() {
        val saved = imported.copy(confirmed = true)
        val result = ImportMerge.merge(listOf(saved), listOf(imported.copy(distanceMeters = 3100.0)))
        assertTrue(result.swims.single().isConfirmed)
    }
}

class LakeSensorTest {
    @Test fun parsesLakeCaneReading() {
        val r = LakeSensor.parseLakeCane("9504,12/10/2026,17:00:34,74.0,0")!!
        assertEquals(74.0, r.tempF, 0.0)
        val expected = java.time.LocalDateTime.of(2026, 12, 10, 17, 0, 34).atZone(LAKE_ZONE).toInstant().toEpochMilli()
        assertEquals(expected, r.takenAtMillis)
    }

    @Test fun ignoresPoolsAndJunk() {
        assertNull(LakeSensor.parseLakeCane("9501,12/10/2026,17:00:07,80.5,0"))
        assertNull(LakeSensor.parseLakeCane("9504,12/10/2026,17:00:34,-196.6,0"))
        assertNull(LakeSensor.parseLakeCane("garbage"))
    }

    @Test fun conditionsPreferTheSensor() {
        val c = Conditions(80.0, 70.0, 5.0, 3.0, 0, 0)
        assertEquals(70.0, c.waterTempF, 0.0)
        assertEquals(74.0, c.copy(sensor = SensorReading(74.0, 0)).waterTempF, 0.0)
    }
}

class MqttCodecTest {
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    @Test fun connectWithLogin() {
        val p = MqttCodec.connect("c1", "u", "p")
        // header, length 20, "MQTT", level 4, flags user+pass+clean, keepalive 60, ids
        assertEquals("1014" + "00044d515454" + "04" + "c2" + "003c" + "00026331" + "000175" + "000170", hex(p))
    }

    @Test fun subscribeLayout() {
        assertEquals("820a" + "0001" + "0005612f622f23" + "00", hex(MqttCodec.subscribe(1, "a/b/#")))
    }

    @Test fun readerHandlesSplitAndMergedFrames() {
        val r = MqttCodec.Reader()
        val connack = byteArrayOf(0x20, 0x02, 0x00, 0x00)
        val publish = byteArrayOf(0x30, 0x05, 0x00, 0x01, 't'.code.toByte(), 'h'.code.toByte(), 'i'.code.toByte())
        assertTrue(r.feed(connack.copyOfRange(0, 1)).isEmpty())
        val both = r.feed(connack.copyOfRange(1, 4) + publish.copyOfRange(0, 3))
        assertEquals(1, both.size)
        assertEquals(MqttCodec.CONNACK, both[0].first)
        assertEquals(0, MqttCodec.connackCode(both[0].third))
        val rest = r.feed(publish.copyOfRange(3, publish.size))
        assertEquals(MqttCodec.PUBLISH, rest[0].first)
        val pub = MqttCodec.parsePublish(rest[0].second, rest[0].third)
        assertEquals("t", pub.topic)
        assertEquals("hi", String(pub.payload))
    }

    @Test fun longPacketLength() {
        val payload = "9504,12/10/2026,17:00:34,74.0,0".repeat(10).toByteArray()
        val topic = "ymca/feeds/9504".toByteArray()
        val body = byteArrayOf(0, topic.size.toByte()) + topic + payload
        val header = byteArrayOf(0x30, ((body.size % 128) or 0x80).toByte(), (body.size / 128).toByte())
        val got = MqttCodec.Reader().feed(header + body)
        assertEquals(1, got.size)
        val pub = MqttCodec.parsePublish(got[0].second, got[0].third)
        assertEquals("ymca/feeds/9504", pub.topic)
        assertEquals(payload.size, pub.payload.size)
    }
}
