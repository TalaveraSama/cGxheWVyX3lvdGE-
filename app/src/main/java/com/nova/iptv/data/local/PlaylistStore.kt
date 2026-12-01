package com.nova.iptv.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.remote.novaJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer

private val Context.dataStore by preferencesDataStore(name = "nova_playlists")

/**
 * Persists the user's playlists (Xtream / M3U / Stalker) and which one is active.
 * Stored as a JSON string in DataStore preferences.
 */
class PlaylistStore(private val context: Context) {

    private val keyList = stringPreferencesKey("playlists_json")
    private val keyActive = stringPreferencesKey("active_id")

    val playlists: Flow<List<Playlist>> = context.dataStore.data.map { prefs ->
        prefs[keyList]?.let { json ->
            runCatching { novaJson.decodeFromString(ListSerializer(Playlist.serializer()), json) }
                .getOrNull()
        } ?: emptyList()
    }

    suspend fun activeId(): String? = context.dataStore.data.first()[keyActive]?.takeIf { it.isNotBlank() }

    suspend fun saveAll(list: List<Playlist>) {
        context.dataStore.edit { prefs ->
            prefs[keyList] = novaJson.encodeToString(ListSerializer(Playlist.serializer()), list)
        }
    }

    suspend fun setActive(id: String) {
        context.dataStore.edit { prefs -> prefs[keyActive] = id }
    }
}
