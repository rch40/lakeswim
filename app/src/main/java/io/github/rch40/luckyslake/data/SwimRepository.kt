package io.github.rch40.luckyslake.data

import android.content.Context
import io.github.rch40.luckyslake.domain.ImportMerge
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
    // coerceInputValues turns values older versions wrote (like the "MIXED" stroke) into null.
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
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

    /** Merges imported swims; see [ImportMerge]. Returns how many new swims were added. */
    suspend fun mergeImported(imported: List<Swim>): Int {
        var added = 0
        update { list ->
            val result = ImportMerge.merge(list, imported)
            added = result.added
            result.swims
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
