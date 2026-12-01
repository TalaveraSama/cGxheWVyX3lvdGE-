package com.nova.iptv.data.remote

import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.model.domain.*
import com.nova.iptv.data.model.xtream.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Xtream Codes / XUI.One client. Builds the standard panel_api.php endpoints and
 * the /live, /movie, /series stream URLs.
 */
class XtreamClient(private val playlist: Playlist) : PortalClient {

    private val base = playlist.serverUrl.trim().trimEnd('/')
    private val user = playlist.username.trim()
    private val pass = playlist.password.trim()
    private val api: XtreamApi = buildRetrofit("$base/").create(XtreamApi::class.java)

    override val portalName: String
        get() = playlist.name.ifBlank { base }

    override suspend fun testConnection() = withContext(Dispatchers.IO) {
        val auth = runCatching { api.authenticate(user, pass) }.getOrElse {
            throw PortalException("No se pudo conectar con el servidor Xtream.", it)
        }
        val ok = auth.user_info.auth == 1 ||
            auth.user_info.status.equals("active", ignoreCase = true) ||
            !auth.user_info.username.isNullOrBlank()
        if (!ok) {
            throw PortalException(
                auth.user_info.message ?: "Credenciales rechazadas por el servidor."
            )
        }
    }

    override suspend fun getLiveCategories(): List<Category> = withContext(Dispatchers.IO) {
        api.getLiveCategories(user, pass).map { Category(it.category_id, it.category_name) }
    }

    override suspend fun getLiveStreams(categoryId: String?): List<LiveChannel> =
        withContext(Dispatchers.IO) {
            api.getLiveStreams(user, pass, categoryId = categoryId?.ifBlank { null })
                .map { s ->
                    LiveChannel(
                        id = s.stream_id.toString(),
                        name = s.name,
                        logo = s.stream_icon?.takeIf { it.isNotBlank() },
                        epgId = s.epg_channel_id?.takeIf { it.isNotBlank() } ?: s.stream_id.toString(),
                        categoryId = s.category_id ?: "",
                        streamUrl = liveUrl(s.stream_id),
                    )
                }
        }

    override suspend fun getVodCategories(): List<Category> = withContext(Dispatchers.IO) {
        api.getVodCategories(user, pass).map { Category(it.category_id, it.category_name) }
    }

    override suspend fun getVodStreams(categoryId: String?): List<VodItem> =
        withContext(Dispatchers.IO) {
            api.getVodStreams(user, pass, categoryId = categoryId?.ifBlank { null })
                .map { v ->
                    VodItem(
                        id = v.stream_id.toString(),
                        name = v.name,
                        poster = v.cover?.takeIf { it.isNotBlank() },
                        categoryId = v.category_id ?: "",
                        containerExtension = v.container_extension,
                        plot = v.plot,
                        year = v.releaseDate,
                        genre = v.genre,
                        rating = v.rating,
                        streamUrl = vodUrl(v.stream_id, v.container_extension),
                    )
                }
        }

    override suspend fun getVodInfo(id: String): VodItem = withContext(Dispatchers.IO) {
        val resp = api.getVodInfo(user, pass, vodId = id)
        val data = resp.movie_data
        val info = resp.info
        val streamId = data?.stream_id ?: id.toIntOrNull() ?: 0
        VodItem(
            id = streamId.toString(),
            name = info?.name ?: data?.name ?: "",
            poster = (info?.cover ?: info?.movie_image)?.takeIf { it.isNotBlank() },
            categoryId = "",
            containerExtension = data?.container_extension,
            plot = info?.plot,
            year = info?.releaseDate,
            genre = info?.genre,
            rating = info?.rating,
            streamUrl = vodUrl(streamId, data?.container_extension),
        )
    }

    override suspend fun getSeriesCategories(): List<Category> = withContext(Dispatchers.IO) {
        api.getSeriesCategories(user, pass).map { Category(it.category_id, it.category_name) }
    }

    override suspend fun getSeries(categoryId: String?): List<SeriesItem> =
        withContext(Dispatchers.IO) {
            api.getSeries(user, pass, categoryId = categoryId?.ifBlank { null })
                .map { s ->
                    SeriesItem(
                        id = s.series_id.toString(),
                        name = s.name,
                        poster = s.cover?.takeIf { it.isNotBlank() },
                        categoryId = s.category_id ?: "",
                        plot = s.plot,
                        year = s.releaseDate,
                        genre = s.genre,
                        rating = s.rating,
                    )
                }
        }

    override suspend fun getSeriesInfo(id: String): SeriesDetail = withContext(Dispatchers.IO) {
        val resp = api.getSeriesInfo(user, pass, seriesId = id)
        val info = resp.info
        val base = SeriesItem(
            id = id,
            name = info?.name ?: "",
            poster = info?.cover?.takeIf { it.isNotBlank() },
            categoryId = info?.category_id ?: "",
            plot = info?.plot,
            year = info?.releaseDate,
            genre = info?.genre,
            rating = info?.rating,
        )

        val seasons = resp.episodes.orEmpty().toSortedMap(compareBy { it.toIntOrNull() ?: 0 })
            .mapNotNull { (seasonKey, eps) ->
                val seasonNum = seasonKey.toIntOrNull() ?: return@mapNotNull null
                val list = eps.values.mapNotNull { ep -> mapEpisode(ep, seasonNum) }
                seasonNum to list
            }.toMap()

        SeriesDetail(info = base, seasons = seasons)
    }

    override suspend fun getEpgNowNext(epgId: String): EpgNowNext = withContext(Dispatchers.IO) {
        val streamId = epgId.toIntOrNull() ?: return@withContext EpgNowNext(null, null)
        val listings = runCatching {
            api.getShortEpg(user, pass, streamId = streamId.toString(), limit = 10)
                .epg_listings.orEmpty()
        }.getOrElse { emptyList() }

        val programs = listings.mapNotNull { item ->
            val start = item.start_timestamp?.toLongOrNull() ?: item.start?.toUnix()
            val end = item.stop_timestamp?.toLongOrNull() ?: item.end?.toUnix()
            if (start == null || end == null) return@mapNotNull null
            EpgProgram(
                title = item.title ?: "Sin título",
                startEpoch = start,
                endEpoch = end,
                description = item.description,
            )
        }.sortedBy { it.startEpoch }

        val now = System.currentTimeMillis() / 1000
        val current = programs.firstOrNull { it.startEpoch <= now && it.endEpoch > now }
        val next = programs.firstOrNull { it.startEpoch > now }
        EpgNowNext(current, next)
    }

    private fun mapEpisode(ep: XcEpisode, seasonNum: Int): Episode? {
        val id = ep.id ?: return null
        val streamId = id.toIntOrNull() ?: return null
        return Episode(
            id = id,
            seasonNum = seasonNum,
            episodeNum = ep.episode_num?.toIntOrNull(),
            title = ep.title ?: ep.info?.name ?: ep.info?.title(),
            poster = ep.info?.movie_image?.takeIf { it.isNotBlank() },
            plot = ep.info?.plot ?: ep.info?.overview,
            containerExtension = ep.container_extension,
            streamUrl = seriesUrl(streamId, ep.container_extension),
            duration = ep.info?.duration,
        )
    }

    private fun liveUrl(streamId: Int): String =
        "$base/live/$user/$pass/$streamId.m3u8"

    private fun vodUrl(streamId: Int, ext: String?): String {
        val e = ext?.takeIf { it.isNotBlank() } ?: "mp4"
        return "$base/movie/$user/$pass/$streamId.$e"
    }

    private fun seriesUrl(streamId: Int, ext: String?): String {
        val e = ext?.takeIf { it.isNotBlank() } ?: "mp4"
        return "$base/series/$user/$pass/$streamId.$e"
    }
}

private fun XcEpisodeInfo.title(): String? = name ?: overview

private val MONTHS = mapOf(
    "jan" to 0, "feb" to 1, "mar" to 2, "apr" to 3, "may" to 4, "jun" to 5,
    "jul" to 6, "aug" to 7, "sep" to 8, "oct" to 9, "nov" to 10, "dec" to 11,
)

/** Parse a few common EPG timestamp formats into unix seconds. */
private fun String.toUnix(): Long? {
    val s = this.trim()
    // "yyyy-MM-dd HH:mm:ss" (server local time) — best effort, treat as UTC.
    val cleaned = s.replace("T", " ").replace("Z", "")
    return try {
        val parts = cleaned.split(" ")
        if (parts.size == 2) {
            val date = parts[0].split("-")
            val time = parts[1].split(":")
            if (date.size == 3 && time.size >= 2) {
                val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                cal.set(
                    date[0].toInt(), MONTHS[date[1].lowercase()] ?: (date[1].toIntOrNull()?.minus(1) ?: 0),
                    date[2].toInt(),
                    time[0].toInt(), time[1].toInt(), time.getOrNull(2)?.toIntOrNull() ?: 0
                )
                cal.timeInMillis / 1000
            } else null
        } else null
    } catch (_: Exception) {
        null
    }
}
