package com.nova.iptv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.iptv.data.PlayerBridge
import com.nova.iptv.data.model.domain.Category
import com.nova.iptv.data.model.domain.EpgNowNext
import com.nova.iptv.data.model.domain.LiveChannel
import com.nova.iptv.data.model.domain.Playable
import com.nova.iptv.data.model.domain.PlayableType
import com.nova.iptv.data.repository.PortalRepository
import com.nova.iptv.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val ALL_CATEGORY = "__all__"

class LiveViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: PortalRepository = app.repository

    private val _categories = MutableStateFlow<Resource<List<Category>>>(Resource.Loading)
    val categories: StateFlow<Resource<List<Category>>> = _categories.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    private val _channels = MutableStateFlow<Resource<List<LiveChannel>>>(Resource.Loading)
    val channels: StateFlow<Resource<List<LiveChannel>>> = _channels.asStateFlow()

    private val _epg = MutableStateFlow<Map<String, EpgNowNext>>(emptyMap())
    val epg: StateFlow<Map<String, EpgNowNext>> = _epg.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _categories.value = try {
                Resource.Success(repo.client().getLiveCategories())
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudieron cargar las categorías.")
            }
            _categories.value.getOrNull()?.firstOrNull()?.let { selectCategory(it) }
        }
    }

    fun selectCategory(category: Category) {
        _selectedCategory.value = category
        _epg.value = emptyMap()
        viewModelScope.launch { loadChannels(category.id) }
    }

    private fun loadChannels(categoryId: String) {
        viewModelScope.launch {
            _channels.value = Resource.Loading
            val result = try {
                val id = categoryId.takeIf { it != ALL_CATEGORY }
                Resource.Success(repo.client().getLiveStreams(id))
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudieron cargar los canales.")
            }
            _channels.value = result
            // Warm up EPG for the first visible channels so now/next shows inline.
            result.getOrNull()?.take(25)?.forEach { loadEpg(it) }
        }
    }

    fun loadEpg(channel: LiveChannel) {
        if (_epg.value.containsKey(channel.id)) return
        viewModelScope.launch {
            val result = runCatching {
                repo.client().getEpgNowNext(channel.epgId ?: channel.id)
            }.getOrElse { EpgNowNext(null, null) }
            _epg.value = _epg.value + (channel.id to result)
        }
    }

    fun prepare(channel: LiveChannel): Playable {
        return Playable(
            title = channel.name,
            url = channel.streamUrl,
            logo = channel.logo,
            type = PlayableType.LIVE,
        ).also { PlayerBridge.current = it }
    }
}
