package com.sonora.music.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_prefs")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val dynamicAccent: Boolean = true,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val skipSilence: Boolean = false,
    val autoplayRadio: Boolean = true,
    val recentSearches: List<String> = emptyList()
)

class AppPreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_ACCENT = booleanPreferencesKey("dynamic_accent")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val AUTOPLAY_RADIO = booleanPreferencesKey("autoplay_radio")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.AMOLED
        val quality = prefs[Keys.AUDIO_QUALITY]?.let { name ->
            AudioQuality.entries.firstOrNull { it.name == name }
        } ?: AudioQuality.HIGH
        val recents = prefs[Keys.RECENT_SEARCHES]?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
        } ?: emptyList()

        UserSettings(
            themeMode = theme,
            dynamicAccent = prefs[Keys.DYNAMIC_ACCENT] ?: true,
            audioQuality = quality,
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
            autoplayRadio = prefs[Keys.AUTOPLAY_RADIO] ?: true,
            recentSearches = recents
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicAccent(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ACCENT] = enabled }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.dataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun setAutoplayRadio(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTOPLAY_RADIO] = enabled }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.let { raw ->
                runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
            } ?: emptyList()
            val updated = (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) }).take(10)
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(updated)
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.let { raw ->
                runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
            } ?: emptyList()
            val updated = current.filterNot { it.equals(query, ignoreCase = true) }
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(updated)
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { prefs ->
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(emptyList<String>())
        }
    }
}
