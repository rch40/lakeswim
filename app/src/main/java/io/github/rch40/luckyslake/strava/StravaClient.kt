package io.github.rch40.luckyslake.strava

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import io.github.rch40.luckyslake.BuildConfig
import io.github.rch40.luckyslake.domain.LakeCane
import io.github.rch40.luckyslake.domain.Polyline
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Strava sign-in and swim import.
 *
 * Prototype note: Strava's token exchange needs the app's client secret, which here is built
 * into the app from secrets.properties. A published app should do the exchange on a server.
 */
class StravaClient(context: Context) {
    companion object {
        const val REDIRECT_URI = "luckyslake://localhost/strava"
        private const val PREFS = "strava"
    }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    val isConfigured: Boolean get() = BuildConfig.STRAVA_CLIENT_ID.isNotBlank() && BuildConfig.STRAVA_CLIENT_SECRET.isNotBlank()
    val isConnected: Boolean get() = prefs.getString("refresh_token", null) != null
    val athleteName: String? get() = prefs.getString("athlete_name", null)

    /** Opens in the Strava app if installed, otherwise in the browser. */
    fun authorizeUri(): Uri = Uri.parse("https://www.strava.com/oauth/mobile/authorize").buildUpon()
        .appendQueryParameter("client_id", BuildConfig.STRAVA_CLIENT_ID)
        .appendQueryParameter("redirect_uri", REDIRECT_URI)
        .appendQueryParameter("response_type", "code")
        .appendQueryParameter("approval_prompt", "auto")
        .appendQueryParameter("scope", "activity:read_all")
        .build()

    /** True if [uri] is Strava sending the swimmer back to us. */
    fun isRedirect(uri: Uri?): Boolean = uri?.toString()?.startsWith(REDIRECT_URI) == true

    /** Finishes sign-in from the redirect. Throws with a readable message if Strava refused. */
    suspend fun completeSignIn(uri: Uri) {
        uri.getQueryParameter("error")?.let { error("Strava sign-in was cancelled ($it)") }
        val code = uri.getQueryParameter("code") ?: error("Strava didn't return a sign-in code")
        val scope = uri.getQueryParameter("scope").orEmpty()
        if (!scope.contains("activity:read")) error("Please allow access to your activities to import swims")
        val token = tokenRequest("grant_type" to "authorization_code", "code" to code)
        saveToken(token)
    }

    fun disconnect() = prefs.edit { clear() }

    /** Fetches swims since [since] and keeps the ones whose GPS puts them at Lake Cane. */
    suspend fun importSwims(since: Instant = Instant.now().minus(90, ChronoUnit.DAYS)): List<Swim> {
        val accessToken = validAccessToken()
        val activities = mutableListOf<Activity>()
        var page = 1
        while (true) {
            val url = "https://www.strava.com/api/v3/athlete/activities?after=${since.epochSecond}&per_page=100&page=$page"
            val batch = json.decodeFromString(ListSerializer(Activity.serializer()), get(url, accessToken))
            activities += batch
            if (batch.size < 100) break
            page++
        }
        return activities.filter { it.isSwim }.mapNotNull { it.toLakeCaneSwim() }
    }

    private fun Activity.toLakeCaneSwim(): Swim? {
        val route = map?.summaryPolyline?.takeIf { it.isNotBlank() }?.let(Polyline::decode).orEmpty()
        val atLake = when {
            route.isNotEmpty() -> LakeCane.routeIsAtLake(route)
            startLatLng?.size == 2 -> LakeCane.contains(startLatLng[0], startLatLng[1])
            else -> false // No GPS at all is almost always a pool swim.
        }
        if (!atLake) return null
        val start = Instant.parse(startDate)
        return Swim(
            id = "strava-$id",
            source = SwimSource.STRAVA,
            externalId = "strava:$id",
            startMillis = start.toEpochMilli(),
            endMillis = start.plusSeconds(elapsedTime).toEpochMilli(),
            distanceMeters = distance,
            notes = name,
            locationConfirmed = true,
            confirmed = false,
            diagnostics = "Strava activity $id, $sportType, ${distance.toInt()} m, " +
                "${elapsedTime / 60} min, ${route.size} route points",
        )
    }

    private suspend fun validAccessToken(): String {
        val expiresAt = prefs.getLong("expires_at", 0)
        val access = prefs.getString("access_token", null)
        if (access != null && Instant.now().epochSecond < expiresAt - 120) return access
        val refresh = prefs.getString("refresh_token", null) ?: error("Connect Strava first")
        val token = tokenRequest("grant_type" to "refresh_token", "refresh_token" to refresh)
        saveToken(token)
        return token.accessToken
    }

    private fun saveToken(token: TokenResponse) = prefs.edit {
        putString("access_token", token.accessToken)
        // Strava invalidates the old refresh token as soon as it issues a new one.
        putString("refresh_token", token.refreshToken)
        putLong("expires_at", token.expiresAt)
        token.athlete?.let { putString("athlete_name", listOfNotNull(it.firstname, it.lastname).joinToString(" ")) }
    }

    private suspend fun tokenRequest(vararg params: Pair<String, String>): TokenResponse {
        val all = listOf(
            "client_id" to BuildConfig.STRAVA_CLIENT_ID,
            "client_secret" to BuildConfig.STRAVA_CLIENT_SECRET,
        ) + params
        val body = all.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
        val text = http("https://www.strava.com/oauth/token", method = "POST", body = body)
        return json.decodeFromString(TokenResponse.serializer(), text)
    }

    private suspend fun get(url: String, accessToken: String) = http(url, bearer = accessToken)

    private suspend fun http(url: String, method: String = "GET", body: String? = null, bearer: String? = null): String =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            bearer?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            try {
                val code = conn.responseCode
                if (code == 429) error("Strava rate limit reached. Try again in 15 minutes.")
                if (code == 401) {
                    disconnect()
                    error("Strava access was revoked. Please connect again.")
                }
                if (code !in 200..299) {
                    val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    error("Strava returned $code ${err.take(200)}")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
}

@Serializable
private data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_at") val expiresAt: Long,
    val athlete: Athlete? = null,
)

@Serializable
private data class Athlete(val firstname: String? = null, val lastname: String? = null)

@Serializable
private data class Activity(
    val id: Long,
    val name: String = "",
    val distance: Double = 0.0,
    @SerialName("elapsed_time") val elapsedTime: Long = 0,
    val type: String = "",
    @SerialName("sport_type") val sportType: String = "",
    @SerialName("start_date") val startDate: String,
    @SerialName("start_latlng") val startLatLng: List<Double>? = null,
    val map: ActivityMap? = null,
) {
    val isSwim: Boolean get() = sportType == "Swim" || type == "Swim"
}

@Serializable
private data class ActivityMap(@SerialName("summary_polyline") val summaryPolyline: String? = null)
