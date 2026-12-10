package io.github.rch40.luckyslake.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import io.github.rch40.luckyslake.domain.DistanceSample
import io.github.rch40.luckyslake.domain.LakeCane
import io.github.rch40.luckyslake.domain.SessionDistance
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Imports open water swims from Health Connect, Android's equivalent of Apple Health.
 * Garmin Connect, Samsung Health, Google Fit/Fitbit and others can write workouts there,
 * so this one importer covers most watches.
 */
class HealthConnectImporter(private val context: Context) {

    enum class Status { AVAILABLE, NOT_INSTALLED, UPDATE_REQUIRED }

    companion object {
        /** Lets a refresh look further back than 30 days once granted. */
        private const val READ_HISTORY = "android.permission.health.READ_HEALTH_DATA_HISTORY"

        /** Android 15+: read routes from other apps without asking for each session. */
        private const val READ_ROUTES = "android.permission.health.READ_EXERCISE_ROUTES"

        val REQUIRED_PERMISSIONS = setOf(
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
        )
        val ALL_PERMISSIONS = REQUIRED_PERMISSIONS + READ_HISTORY + READ_ROUTES

        fun permissionContract() = PermissionController.createRequestPermissionResultContract()
    }

    fun status(): Status = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> Status.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Status.UPDATE_REQUIRED
        else -> Status.NOT_INSTALLED
    }

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun hasPermissions(): Boolean =
        client.permissionController.getGrantedPermissions().containsAll(REQUIRED_PERMISSIONS)

    /** Reads open water swims since [since] and keeps the ones at Lake Cane. */
    suspend fun importSwims(since: Instant = Instant.now().minus(90, ChronoUnit.DAYS)): List<Swim> {
        val sessions = mutableListOf<ExerciseSessionRecord>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.after(since),
                    pageToken = pageToken,
                ),
            )
            sessions += response.records
            pageToken = response.pageToken
        } while (pageToken != null)

        return sessions
            .filter { it.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER }
            .mapNotNull { session -> toSwim(session) }
    }

    private suspend fun toSwim(session: ExerciseSessionRecord): Swim? {
        val routeResult = session.exerciseRouteResult
        val locationConfirmed: Boolean
        if (routeResult is ExerciseRouteResult.Data) {
            val points = routeResult.exerciseRoute.route.map { it.latitude to it.longitude }
            if (!LakeCane.routeIsAtLake(points)) return null // Swim was somewhere else.
            locationConfirmed = true
        } else {
            // No route shared with us. Keep it but flag it so the swimmer can confirm or delete it.
            locationConfirmed = false
        }

        // Only count distance written by the same app as the swim (e.g. Garmin Connect),
        // and only records inside the swim's time window. See SessionDistance for why.
        val samples = client.readRecords(
            ReadRecordsRequest(
                recordType = DistanceRecord::class,
                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
                dataOriginFilter = setOf(session.metadata.dataOrigin),
            ),
        ).records.map { DistanceSample(it.startTime.toEpochMilli(), it.endTime.toEpochMilli(), it.distance.inMeters) }
        val distance = SessionDistance.fromSamples(
            session.startTime.toEpochMilli(), session.endTime.toEpochMilli(), samples,
        ) ?: client.aggregate(
            AggregateRequest(
                metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
                dataOriginFilter = setOf(session.metadata.dataOrigin),
            ),
        )[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0

        val diagnostics = runCatching { describe(session, distance) }.getOrElse { "Diagnostics failed: ${it.message}" }

        return Swim(
            id = "hc-${session.metadata.id}",
            source = SwimSource.HEALTH_CONNECT,
            externalId = "hc:${session.metadata.id}",
            startMillis = session.startTime.toEpochMilli(),
            endMillis = session.endTime.toEpochMilli(),
            distanceMeters = distance,
            notes = session.notes.orEmpty(),
            locationConfirmed = locationConfirmed,
            diagnostics = diagnostics,
            confirmed = false,
        )
    }

    /** A readable summary of every distance record Health Connect holds for the swim's time window. */
    private suspend fun describe(session: ExerciseSessionRecord, aggregated: Double): String {
        val records = client.readRecords(
            ReadRecordsRequest(
                recordType = DistanceRecord::class,
                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
            ),
        ).records
        val origin = session.metadata.dataOrigin.packageName
        val minutes = java.time.Duration.between(session.startTime, session.endTime).toMinutes()
        val lapMeters = session.laps.mapNotNull { it.length?.inMeters }
        return buildString {
            appendLine("Session from $origin, $minutes min, ${session.segments.size} segments, ${session.laps.size} laps")
            if (lapMeters.isNotEmpty()) appendLine("Laps total: ${lapMeters.sum().toInt()} m")
            appendLine("Swim distance used: ${aggregated.toInt()} m")
            appendLine("Distance records in window: ${records.size}")
            records.groupBy { it.metadata.dataOrigin.packageName }.forEach { (pkg, recs) ->
                appendLine("  $pkg: ${recs.size} records, sum ${recs.sumOf { it.distance.inMeters }.toInt()} m")
            }
            records.take(8).forEach { r ->
                val secs = java.time.Duration.between(r.startTime, r.endTime).seconds
                appendLine("  ${r.startTime.atZone(io.github.rch40.luckyslake.domain.LAKE_ZONE).toLocalTime()} +${secs}s: ${r.distance.inMeters.toInt()} m")
            }
            if (records.size > 8) appendLine("  …${records.size - 8} more")
        }.trim()
    }
}
