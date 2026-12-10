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
import io.github.rch40.luckyslake.domain.LakeCane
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

        // Only count distance written by the same app as the swim (e.g. Garmin Connect).
        // Without this filter, distance from other apps over the same time (the phone's
        // step tracker, a second fitness app) gets added on top and inflates the swim.
        val distance = client.aggregate(
            AggregateRequest(
                metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
                dataOriginFilter = setOf(session.metadata.dataOrigin),
            ),
        )[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0

        return Swim(
            id = "hc-${session.metadata.id}",
            source = SwimSource.HEALTH_CONNECT,
            externalId = "hc:${session.metadata.id}",
            startMillis = session.startTime.toEpochMilli(),
            endMillis = session.endTime.toEpochMilli(),
            distanceMeters = distance,
            notes = session.notes.orEmpty(),
            locationConfirmed = locationConfirmed,
        )
    }
}
