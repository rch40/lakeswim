package io.github.rch40.luckyslake.data

import android.content.Context
import androidx.core.content.edit
import io.github.rch40.luckyslake.domain.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/** Keeps the swimmer's settings on the phone until there is a Lucky's account to sync with. */
class ProfileRepository(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _profile = MutableStateFlow(
        prefs.getString("profile", null)
            ?.let { runCatching { json.decodeFromString(Profile.serializer(), it) }.getOrNull() }
            ?: Profile(),
    )
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    fun save(profile: Profile) {
        prefs.edit { putString("profile", json.encodeToString(Profile.serializer(), profile)) }
        _profile.value = profile
    }
}
