package io.github.rch40.luckyslake.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.rch40.luckyslake.data.ProfileRepository
import io.github.rch40.luckyslake.data.SampleSwimmers
import io.github.rch40.luckyslake.data.SwimRepository
import io.github.rch40.luckyslake.domain.Conditions
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Profile
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.Weather
import io.github.rch40.luckyslake.domain.fromCode
import io.github.rch40.luckyslake.domain.localDate
import io.github.rch40.luckyslake.domain.SwimmerSwims
import android.net.Uri
import io.github.rch40.luckyslake.domain.LakeSensor
import io.github.rch40.luckyslake.health.HealthConnectImporter
import io.github.rch40.luckyslake.sensor.LakeSensorClient
import io.github.rch40.luckyslake.strava.StravaClient
import io.github.rch40.luckyslake.weather.WeatherClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface ConditionsState {
    data object Loading : ConditionsState
    /** [sensorProblem] explains why the live water temperature is missing, when the sensor is set up. */
    data class Loaded(val conditions: Conditions, val sensorProblem: String? = null) : ConditionsState
    data class Failed(val message: String) : ConditionsState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SwimRepository(app)
    private val profiles = ProfileRepository(app)
    val profile: StateFlow<Profile> = profiles.profile

    fun saveProfile(profile: Profile) {
        profiles.save(profile)
        _message.value = "Settings saved"
    }
    private val weather = WeatherClient()
    private val sensor = LakeSensorClient()
    val healthConnect = HealthConnectImporter(app)
    val strava = StravaClient(app)

    private val _stravaConnected = MutableStateFlow(strava.isConnected)
    val stravaConnected: StateFlow<Boolean> = _stravaConnected.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    /** Logged (confirmed) swims, newest first. These are the ones that count. */
    val swims: StateFlow<List<Swim>> = repository.swims
        .map { list -> list.filter { !it.deleted && it.isConfirmed } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Imported swims waiting for the swimmer to confirm or dismiss. */
    val toReview: StateFlow<List<Swim>> = repository.swims
        .map { list -> list.filter { it.needsReview } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun confirmSwim(swim: Swim) {
        // Adding a swim is the swimmer vouching it was at Lake Cane. For a swim from today,
        // fill in weather and water temp from current conditions, as a new log would.
        val now = currentConditions()?.takeIf { swim.localDate() == LocalDate.now(LAKE_ZONE) }
        val logged = swim.copy(
            confirmed = true,
            locationConfirmed = true,
            weather = swim.weather ?: now?.let { Weather.fromCode(it.weatherCode) },
            waterTempF = swim.waterTempF ?: now?.waterTempF?.toInt(),
            weatherSummary = swim.weatherSummary.ifBlank { now?.summary.orEmpty() },
        )
        viewModelScope.launch { repository.upsert(logged) }
        _message.value = "Added ${swim.crossings} crossing(s) to your log"
    }

    val sampleSwimmers: List<SwimmerSwims> = SampleSwimmers.generate(LocalDate.now(LAKE_ZONE))

    private val _conditions = MutableStateFlow<ConditionsState>(ConditionsState.Loading)
    val conditions: StateFlow<ConditionsState> = _conditions.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    /** One-off status text for a snackbar. */
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            repository.load()
            // Auto-update on launch, like the iOS app, when the swimmer has already connected.
            if (healthConnect.status() == HealthConnectImporter.Status.AVAILABLE &&
                runCatching { healthConnect.hasPermissions() }.getOrDefault(false)
            ) {
                importFromHealthConnect(quiet = true)
            }
            if (strava.isConnected) importFromStrava(quiet = true)
        }
        refreshConditions()
    }

    fun refreshConditions() {
        _conditions.value = ConditionsState.Loading
        viewModelScope.launch {
            // Weather and the lake sensor load side by side; the sensor is optional.
            val sensorResult = async {
                runCatching { sensor.latestReading() }.getOrElse { Result.failure(it) }.mapCatching {
                    check(System.currentTimeMillis() - it.takenAtMillis < LakeSensor.MAX_AGE_MILLIS) { "latest reading is over 6 hours old" }
                    it
                }
            }
            _conditions.value = runCatching { weather.fetch() }.fold(
                {
                    val r = sensorResult.await()
                    ConditionsState.Loaded(
                        it.copy(sensor = r.getOrNull()),
                        sensorProblem = if (sensor.isConfigured) r.exceptionOrNull()?.message else null,
                    )
                },
                { ConditionsState.Failed(it.message ?: "Couldn't load weather") },
            )
        }
    }

    fun importFromHealthConnect(quiet: Boolean = false) {
        viewModelScope.launch {
            val result = runCatching { repository.mergeImported(healthConnect.importSwims()) }
            result.onSuccess { added ->
                if (!quiet || added > 0) {
                    _message.value = if (added == 0) "No new Lake Cane swims found" else "$added new swim(s) to review on Home"
                }
            }.onFailure { _message.value = "Import failed: ${it.message}" }
        }
    }

    fun importFromStrava(quiet: Boolean = false) {
        viewModelScope.launch {
            _syncing.value = true
            val result = runCatching { repository.mergeImported(strava.importSwims()) }
            _syncing.value = false
            _stravaConnected.value = strava.isConnected
            result.onSuccess { added ->
                if (!quiet || added > 0) {
                    _message.value = if (added == 0) "No new Lake Cane swims on Strava" else "$added new Strava swim(s) to review on Home"
                }
            }.onFailure { _message.value = it.message ?: "Strava import failed" }
        }
    }

    /** Called with the redirect Strava sends after the swimmer approves access. */
    fun finishStravaSignIn(uri: Uri) {
        viewModelScope.launch {
            runCatching { strava.completeSignIn(uri) }
                .onSuccess {
                    _stravaConnected.value = true
                    _message.value = "Connected to Strava" + (strava.athleteName?.let { " as $it" } ?: "")
                    importFromStrava()
                }
                .onFailure { _message.value = it.message ?: "Strava sign-in failed" }
        }
    }

    fun disconnectStrava() {
        strava.disconnect()
        _stravaConnected.value = false
        _message.value = "Disconnected from Strava"
    }

    fun saveSwim(swim: Swim) {
        viewModelScope.launch { repository.upsert(swim) }
    }

    fun deleteSwim(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun showMessage(text: String) { _message.value = text }

    fun messageShown() { _message.value = null }

    /** Current conditions, if loaded, to pre-fill a new log. */
    fun currentConditions(): Conditions? = (conditions.value as? ConditionsState.Loaded)?.conditions
}
