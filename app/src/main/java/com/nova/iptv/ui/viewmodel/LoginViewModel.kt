package com.nova.iptv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.model.PortalType
import com.nova.iptv.data.remote.PortalException
import com.nova.iptv.data.remote.buildPortalClient
import com.nova.iptv.data.repository.PortalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface LoginState {
    data object Idle : LoginState
    data object Busy : LoginState
    data class Error(val message: String) : LoginState
    data object Success : LoginState
}

data class PlaylistInput(
    val name: String,
    val type: PortalType,
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val portalUrl: String = "",
    val mac: String = "",
    val m3uUrl: String = "",
)

class LoginViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: PortalRepository = app.repository

    val playlists: StateFlow<List<Playlist>> = repo.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val state = MutableStateFlow<LoginState>(LoginState.Idle)

    fun submit(input: PlaylistInput) {
        if (input.name.isBlank()) {
            state.value = LoginState.Error("Ponle un nombre a la lista.")
            return
        }
        val playlist = buildPlaylist(input)
        if (!validate(playlist, input.type)) return

        state.value = LoginState.Busy
        viewModelScope.launch {
            try {
                // Test the connection with a throwaway client before persisting.
                buildPortalClient(playlist).testConnection()
                repo.addPlaylist(playlist)
                state.value = LoginState.Success
            } catch (e: Exception) {
                val msg = if (e is PortalException) e.message else "Error de conexión: ${e.message}"
                state.value = LoginState.Error(msg ?: "No se pudo conectar.")
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.removePlaylist(id) }
    }

    fun use(playlist: Playlist) {
        viewModelScope.launch {
            repo.activate(playlist)
            state.value = LoginState.Success
        }
    }

    private fun validate(pl: Playlist, type: PortalType): Boolean {
        return when (type) {
            PortalType.XTREAM ->
                if (pl.serverUrl.isBlank() || pl.username.isBlank() || pl.password.isBlank()) {
                    state.value = LoginState.Error("Servidor, usuario y contraseña son obligatorios.")
                    false
                } else true
            PortalType.M3U ->
                if (pl.m3uUrl.isBlank()) {
                    state.value = LoginState.Error("La URL de la lista M3U es obligatoria.")
                    false
                } else true
            PortalType.STALKER ->
                if (pl.portalUrl.isBlank()) {
                    state.value = LoginState.Error("La URL del portal Stalker es obligatoria.")
                    false
                } else true
        }
    }

    private fun buildPlaylist(input: PlaylistInput): Playlist = Playlist(
        id = UUID.randomUUID().toString(),
        name = input.name.trim(),
        type = input.type,
        serverUrl = input.serverUrl.trim(),
        username = input.username.trim(),
        password = input.password,
        portalUrl = input.portalUrl.trim(),
        macAddress = input.mac.trim(),
        m3uUrl = input.m3uUrl.trim(),
        addedAt = System.currentTimeMillis(),
    )

    fun reset() {
        state.value = LoginState.Idle
    }
}
