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

class MoviesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: PortalRepository = app.repository

    private val _categories = MutableStateFlow<Resource<List<Category>>>(Resource.Loading)
    val categories: StateFlow<Resource<List<Category>>> = _categories.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    private val _movies = MutableStateFlow<Resource<List<VodItem>>>(Resource.Loading)
    val movies: StateFlow<Resource<List<VodItem>>> = _movies.asStateFlow()

    private val _detail = MutableStateFlow<Resource<VodItem>>(Resource.Loading)
    val detail: StateFlow<Resource<VodItem>> = _detail.asStateFlow()

    init { loadCategories() }

    fun loadCategories() {
        viewModelScope.launch {
            _categories.value = try {
                Resource.Success(repo.client().getVodCategories())
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudieron cargar las categorías.")
            }
            _categories.value.getOrNull()?.firstOrNull()?.let { selectCategory(it) }
        }
    }

    fun selectCategory(category: Category) {
        _selectedCategory.value = category
        viewModelScope.launch {
            _movies.value = Resource.Loading
            _movies.value = try {
                val id = category.id.takeIf { it != ALL_CATEGORY }
                Resource.Success(repo.client().getVodStreams(id))
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudieron cargar las películas.")
            }
        }
    }

    fun openMovie(id: String) {
        viewModelScope.launch {
            _detail.value = Resource.Loading
            _detail.value = try {
                Resource.Success(repo.client().getVodInfo(id))
            } catch (e: Exception) {
                Resource.Error(e.message ?: "No se pudo cargar la película.")
            }
        }
    }

    fun prepare(movie: VodItem): Playable {
        return Playable(title = movie.name, url = movie.streamUrl, logo = movie.poster, type = PlayableType.VOD)
            .also { PlayerBridge.current = it }
    }
}
