package io.github.rch40.luckyslake.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.rch40.luckyslake.data.SampleSwimmers
import io.github.rch40.luckyslake.data.SwimRepository
import io.github.rch40.luckyslake.domain.Conditions
import io.github.rch40.luckyslake.domain.LAKE_ZONE
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.domain.SwimmerSwims
import io.github.rch40.luckyslake.health.HealthConnectImporter
import io.github.rch40.luckyslake.weather.WeatherClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface ConditionsState {
    data object Loading : ConditionsState
    data class Loaded(val conditions: Conditions) : ConditionsState
    data class Failed(val message: String) : ConditionsState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SwimRepository(app)
    private val weather = WeatherClient()
    val healthConnect = HealthConnectImporter(app)

    /** Visible swims, newest first. */
    val swims: StateFlow<List<Swim>> = repository.swims
        .map { list -> list.filter { !it.deleted } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
        }
        refreshConditions()
    }

    fun refreshConditions() {
        _conditions.value = ConditionsState.Loading
        viewModelScope.launch {
            _conditions.value = runCatching { weather.fetch() }
                .fold({ ConditionsState.Loaded(it) }, { ConditionsState.Failed(it.message ?: "Couldn't load weather") })
        }
    }

    fun importFromHealthConnect(quiet: Boolean = false) {
        viewModelScope.launch {
            val result = runCatching { repository.mergeImported(healthConnect.importSwims()) }
            result.onSuccess { added ->
                if (!quiet || added > 0) {
                    _message.value = if (added == 0) "No new Lake Cane swims found" else "Imported $added new swim(s)"
                }
            }.onFailure { _message.value = "Import failed: ${it.message}" }
        }
    }

    fun saveSwim(swim: Swim) {
        viewModelScope.launch { repository.upsert(swim) }
    }

    fun deleteSwim(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun showMessage(text: String) { _message.value = text }

    fun messageShown() { _message.value = null }

    /** Current weather as a one-line note to attach to a new manual swim. */
    fun currentWeatherSummary(): String =
        (conditions.value as? ConditionsState.Loaded)?.conditions?.summary.orEmpty()
}
