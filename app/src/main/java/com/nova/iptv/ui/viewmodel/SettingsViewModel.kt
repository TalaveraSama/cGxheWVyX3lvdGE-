package com.nova.iptv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.repository.PortalRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: PortalRepository = app.repository

    val playlists: StateFlow<List<Playlist>> = repo.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val activeId: StateFlow<String?> = repo.active.map { it?.id }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    fun usePlaylist(playlist: Playlist) {
        viewModelScope.launch { repo.activate(playlist) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.removePlaylist(id) }
    }
}
