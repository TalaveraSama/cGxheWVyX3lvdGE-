package com.nova.iptv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.iptv.data.PlayerBridge
import com.nova.iptv.data.model.domain.*
import com.nova.iptv.data.repository.PortalRepository
import com.nova.iptv.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SeriesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: PortalRepository = app.repository

    private val _categories = MutableStateFlow<Resource<List<Category>>>(Resource.Loading)
    val categories: StateFlow<Resource<List<Category>>> = _categories.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    private val _series = MutableStateFlow<Resource<List<SeriesItem>>>(Resource.Loading)
    val series: StateFlow<Resource<List<SeriesItem>>> = _series.asStateFlow()

    private val _detail = MutableStateFlow<Resource<SeriesDetail>>(Resource.Loading)
    val detail: StateFlow<Resource<SeriesDetail>> = _detail.asStateFlow()

    init { loadCategories() }

    fun loadCategories() {
        viewModelScope.launch {
            _categories.value = try {
                Resource.Success(repo.client().getSeriesCategories())
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudieron cargar las categorías.")
            }
            _categories.value.getOrNull()?.firstOrNull()?.let { selectCategory(it) }
        }
    }

    fun selectCategory(category: Category) {
        _selectedCategory.value = category
        viewModelScope.launch {
            _series.value = Resource.Loading
            _series.value = try {
                val id = category.id.takeIf { it != ALL_CATEGORY }
                Resource.Success(repo.client().getSeries(id))
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudieron cargar las series.")
            }
        }
    }

    fun openSeries(id: String) {
        viewModelScope.launch {
            _detail.value = Resource.Loading
            _detail.value = try {
                Resource.Success(repo.client().getSeriesInfo(id))
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudo cargar la serie.")
            }
        }
    }

    fun prepare(episode: Episode): Playable {
        val title = buildString {
            append(episode.title ?: "Episodio ${episode.episodeNum ?: ""}")
            episode.seasonNum.takeIf { it > 0 }?.let { append(" · T$it") }
            episode.episodeNum?.let { append("E$it") }
        }
        return Playable(title = title, url = episode.streamUrl, logo = episode.poster, type = PlayableType.SERIES)
            .also { PlayerBridge.current = it }
    }
}
