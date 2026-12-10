package io.github.rch40.luckyslake.data

import android.content.Context
import io.github.rch40.luckyslake.domain.Swim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Stores this phone's swims in a JSON file.
 *
 * This is the prototype's stand-in for the shared Lucky's backend. When API access is available,
 * this class is the one place that changes: it would sync with the server instead of a local file.
 */
class SwimRepository(context: Context) {
    private val file = File(context.filesDir, "swims.json")
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val serializer = ListSerializer(Swim.serializer())
    private val mutex = Mutex()

    private val _swims = MutableStateFlow<List<Swim>>(emptyList())
    /** All swims including deleted tombstones; the UI filters those out. */
    val swims: StateFlow<List<Swim>> = _swims.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _swims.value = if (file.exists()) {
                runCatching { json.decodeFromString(serializer, file.readText()) }.getOrDefault(emptyList())
            } else emptyList()
        }
    }

    suspend fun upsert(swim: Swim) = update { list ->
        val i = list.indexOfFirst { it.id == swim.id }
        if (i >= 0) list.toMutableList().also { it[i] = swim } else list + swim
    }

    suspend fun delete(id: String) = update { list ->
        list.mapNotNull { s ->
            when {
                s.id != id -> s
                // Imported swims become tombstones so the next import skips them.
                s.externalId != null -> s.copy(deleted = true)
                else -> null
            }
        }
    }

    /**
     * Adds imported swims that aren't already known by externalId, and refreshes the
     * distance and times of known imports so fixes to the importer apply to old swims.
     * Swims the user edited or deleted are left alone. Returns how many were added.
     */
    suspend fun mergeImported(imported: List<Swim>): Int {
        var added = 0
        update { list ->
            val byExternalId = imported.filter { it.externalId != null }.associateBy { it.externalId }
            val refreshed = list.map { s ->
                val update = s.externalId?.let(byExternalId::get)
                if (update == null || s.edited || s.deleted) s
                else s.copy(
                    startMillis = update.startMillis,
                    endMillis = update.endMillis,
                    distanceMeters = update.distanceMeters,
                    locationConfirmed = s.locationConfirmed || update.locationConfirmed,
                    diagnostics = update.diagnostics,
                )
            }
            val known = list.mapNotNull { it.externalId }.toSet()
            val fresh = byExternalId.values.filter { it.externalId !in known }
            added = fresh.size
            refreshed + fresh
        }
        return added
    }

    private suspend fun update(transform: (List<Swim>) -> List<Swim>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = transform(_swims.value).sortedByDescending { it.startMillis }
            val tmp = File(file.parentFile, "swims.json.tmp")
            tmp.writeText(json.encodeToString(serializer, updated))
            tmp.renameTo(file)
            _swims.value = updated
        }
    }
}
