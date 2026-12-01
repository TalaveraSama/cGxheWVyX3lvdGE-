package com.nova.iptv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.iptv.data.model.domain.Category
import com.nova.iptv.data.repository.PortalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeStats(
    val liveCategories: Int = 0,
    val vodCategories: Int = 0,
    val seriesCategories: Int = 0,
    val portalName: String = "",
    val portalType: String = "",
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: PortalRepository = app.repository

    private val _stats = MutableStateFlow(HomeStats())
    val stats: StateFlow<HomeStats> = _stats.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            val active = repo.active.value
            try {
                val client = repo.client()
                val live = runCatching { client.getLiveCategories().size }.getOrElse { 0 }
                val vod = runCatching { client.getVodCategories().size }.getOrElse { 0 }
                val series = runCatching { client.getSeriesCategories().size }.getOrElse { 0 }
                _stats.value = HomeStats(
                    liveCategories = live,
                    vodCategories = vod,
                    seriesCategories = series,
                    portalName = active?.name ?: "",
                    portalType = active?.type?.label ?: "",
                )
            } catch (_: Exception) {
                _stats.value = HomeStats(
                    portalName = active?.name ?: "",
                    portalType = active?.type?.label ?: "",
                )
            }
        }
    }
}
