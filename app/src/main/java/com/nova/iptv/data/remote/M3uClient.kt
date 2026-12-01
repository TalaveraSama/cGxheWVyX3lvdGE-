package com.nova.iptv.data.remote

import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.model.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * M3U / M3U8 playlist client. M3U is treated as live channels grouped by
 * group-title. VOD and series are not part of a plain M3U, so those return empty.
 */
class M3uClient(private val playlist: Playlist) : PortalClient {

    override val portalName: String
        get() = playlist.name.ifBlank { "Lista M3U" }

    private val mutex = Mutex()
    private var entries: List<M3uParser.RawEntry>? = null

    private suspend fun load(): List<M3uParser.RawEntry> = mutex.withLock {
        entries ?: M3uParser.fetch(playlist.m3uUrl).also { entries = it }
    }

    override suspend fun testConnection() = withContext(Dispatchers.IO) {
        val list = runCatching { load() }.getOrElse { e ->
            throw PortalException("No se pudo leer la lista M3U.", e)
        }
        if (list.isEmpty()) throw PortalException("La lista M3U está vacía.")
    }

    override suspend fun getLiveCategories(): List<Category> = withContext(Dispatchers.IO) {
        val list = load()
        val groups = list.mapNotNull { it.group }.distinct().sorted()
        buildList {
            add(Category(ALL, "Todos"))
            groups.forEach { add(Category(it, it)) }
        }
    }

    override suspend fun getLiveStreams(categoryId: String?): List<LiveChannel> =
        withContext(Dispatchers.IO) {
            val list = load()
            val filtered = if (categoryId == null || categoryId == ALL) {
                list
            } else {
                list.filter { it.group == categoryId }
            }
            filtered.map { it.toLiveChannel(categoryId ?: ALL) }
        }

    // M3U has no VOD / series / EPG by default.
    override suspend fun getVodCategories(): List<Category> = emptyList()
    override suspend fun getVodStreams(categoryId: String?): List<VodItem> = emptyList()
    override suspend fun getVodInfo(id: String): VodItem =
        throw PortalException("Este portal M3U no provee películas.")

    override suspend fun getSeriesCategories(): List<Category> = emptyList()
    override suspend fun getSeries(categoryId: String?): List<SeriesItem> = emptyList()
    override suspend fun getSeriesInfo(id: String): SeriesDetail =
        throw PortalException("Este portal M3U no provee series.")

    override suspend fun getEpgNowNext(epgId: String): EpgNowNext = EpgNowNext(null, null)

    companion object {
        const val ALL = "__all__"
    }
}
