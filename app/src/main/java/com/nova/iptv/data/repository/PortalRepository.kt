package com.nova.iptv.data.repository

import com.nova.iptv.data.local.PlaylistStore
import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.model.PortalType
import com.nova.iptv.data.remote.PortalClient
import com.nova.iptv.data.remote.buildPortalClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/**
 * Central access point for the active portal. Builds the right [PortalClient]
 * for the active [Playlist] and exposes it to the UI.
 */
class PortalRepository(private val store: PlaylistStore) {

    private val _active = MutableStateFlow<Playlist?>(null)
    val active: StateFlow<Playlist?> = _active.asStateFlow()

    private var client: PortalClient? = null

    val playlists: Flow<List<Playlist>> = store.playlists

    /** Load the last active playlist on startup (does not re-persist). */
    suspend fun bootstrap() {
        val activeId = store.activeId()
        val list = store.playlists.first()
        val pl = list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
        pl?.let {
            client = buildPortalClient(it)
            _active.value = it
        }
    }

    /** Make a playlist active and persist it. Builds a fresh client. */
    suspend fun activate(playlist: Playlist) {
        client = buildPortalClient(playlist)
        _active.value = playlist
        store.setActive(playlist.id)
    }

    fun client(): PortalClient =
        client ?: throw PortalException("No hay ninguna lista activa. Agrega una lista primero.")

    fun hasActive(): Boolean = client != null

    suspend fun addPlaylist(playlist: Playlist) {
        val current = store.playlists.first().toMutableList()
        current.removeIf { it.id == playlist.id }
        current.add(playlist)
        store.saveAll(current)
        activate(playlist)
    }

    suspend fun removePlaylist(id: String) {
        val current = store.playlists.first().toMutableList()
        current.removeIf { it.id == id }
        store.saveAll(current)
        if (_active.value?.id == id) {
            client = null
            _active.value = null
            store.setActive("")
        }
    }
}
