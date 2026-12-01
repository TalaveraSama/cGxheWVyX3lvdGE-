package com.nova.iptv.data.remote

import com.nova.iptv.data.model.Playlist
import com.nova.iptv.data.model.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/**
 * Stalker / MAG portal client (Infomir middleware, load.php).
 *
 * The Stalker API is stateful: a `handshake` returns a token that must be sent
 * on every later call together with the device `mac`. Endpoints and response
 * shapes differ from one provider to another, so every parser here is defensive
 * and falls back gracefully when optional fields are missing.
 */
class StalkerClient(private val playlist: Playlist) : PortalClient {

    override val portalName: String
        get() = playlist.name.ifBlank { playlist.portalUrl }

    private val base = playlist.portalUrl.trim().trimEnd('/') + "/"
    private val mac = playlist.macAddress.ifBlank { "00:1A:79:00:00:00" }
    private val api: StalkerApi = buildRetrofit(base).create(StalkerApi::class.java)

    private val mutex = Mutex()
    @Volatile private var token: String = ""
    @Volatile private var authed = false

    private suspend fun ensureAuth() = mutex.withLock {
        if (authed) return@withLock
        val root = raw("handshake", token = "", mac = mac)
        val payload = root["js"] ?: root
        token = payload["token"].asStr()
            ?: payload["js"].asObj()?.get("token").asStr()
            ?: throw PortalException("El portal no devolvió un token de sesión (handshake fallido).")
        // Two-step auth: pull the account profile to "activate" the token.
        runCatching { raw("get_profile", token = token, mac = mac) }
        authed = true
    }

    /** Call load.php and parse the raw JSON body into a JsonObject. */
    private suspend fun raw(
        action: String,
        token: String = this.token,
        mac: String = this.mac,
        genre: String? = null,
        fav: Int? = null,
        id: String? = null,
        chId: String? = null,
        sort: String? = null,
        cmd: String? = null,
        period: String? = null,
    ): JsonObject {
        val body = api.call(
            action = action, token = token, mac = mac,
            genre = genre, fav = fav, id = id, chId = chId,
            sort = sort, cmd = cmd, period = period,
        )
        val text = body.string()
        return novaJson.parseToJsonElement(text).jsonObject
    }

    override suspend fun testConnection() = withContext(Dispatchers.IO) {
        runCatching { ensureAuth() }.getOrElse { e ->
            throw PortalException("No se pudo autenticar con el portal Stalker.", e)
        }
    }

    // ---- Live TV -----------------------------------------------------------

    override suspend fun getLiveCategories(): List<Category> = withContext(Dispatchers.IO) {
        ensureAuth()
        val genres = runCatching { callArray("get_genres") }.getOrElse { emptyList() }
        if (genres.isNotEmpty()) {
            return@withContext buildList {
                add(Category(ALL, "Todos"))
                genres.forEach {
                    val id = it["id"].asStr() ?: return@forEach
                    add(Category(id, it["title"].asStr() ?: it["name"].asStr() ?: id))
                }
            }
        }
        // Fallback: derive categories from channel genres.
        val channels = getLiveStreams(null)
        val names = channels.mapNotNull { it.categoryId }.toSet().sorted()
        buildList {
            add(Category(ALL, "Todos"))
            names.forEach { add(Category(it, it)) }
        }
    }

    override suspend fun getLiveStreams(categoryId: String?): List<LiveChannel> =
        withContext(Dispatchers.IO) {
            ensureAuth()
            val raw = callArray("get_all_channels")
            raw.mapNotNull { ch ->
                val id = ch["id"].asStr() ?: return@mapNotNull null
                val name = ch["name"].asStr() ?: return@mapNotNull null
                val cmd = ch["cmd"].asStr()
                val genre = ch["tv_genre_name"].asStr() ?: ch["tv_genre_id"].asStr() ?: ALL
                LiveChannel(
                    id = id,
                    name = name,
                    logo = ch["logo"].asStr(),
                    epgId = id,
                    categoryId = if (categoryId == null || categoryId == ALL) genre else categoryId,
                    streamUrl = resolveUrl(cmd),
                )
            }.let { list ->
                if (categoryId == null || categoryId == ALL) list
                else list.filter { it.categoryId == categoryId }
            }
        }

    // ---- VOD ---------------------------------------------------------------

    override suspend fun getVodCategories(): List<Category> = withContext(Dispatchers.IO) {
        ensureAuth()
        val genres = callArray("get_vod_genres")
        buildList {
            add(Category(ALL, "Todos"))
            genres.forEach {
                val id = it["id"].asStr() ?: return@forEach
                add(Category(id, it["title"].asStr() ?: it["name"].asStr() ?: id))
            }
        }
    }

    override suspend fun getVodStreams(categoryId: String?): List<VodItem> =
        withContext(Dispatchers.IO) {
            ensureAuth()
            val raw = callArray(
                "get_vod_list",
                mapOf(
                    "genre" to if (categoryId == ALL) null else categoryId,
                    "fav" to "0",
                    "sort" to "title",
                )
            )
            raw.mapNotNull { v ->
                val id = v["id"].asStr() ?: return@mapNotNull null
                VodItem(
                    id = id,
                    name = v["name"].asStr() ?: return@mapNotNull null,
                    poster = v["screenshot"].asStr() ?: v["logo"].asStr(),
                    categoryId = categoryId ?: ALL,
                    containerExtension = null,
                    plot = null,
                    year = null,
                    genre = null,
                    rating = null,
                    streamUrl = resolveUrl(v["cmd"].asStr()),
                )
            }
        }

    override suspend fun getVodInfo(id: String): VodItem = withContext(Dispatchers.IO) {
        ensureAuth()
        val root = raw("get_vod_info", id = id)
        val data = (root["js"] ?: root).asObj()
        val info = data?.get("vod_info").asObj() ?: data?.get("data").asObj()
        val broadcast = data?.get("broadcast").asObj()
        val name = info?.get("name").asStr() ?: info?.get("title").asStr() ?: ""
        val cmd = broadcast?.get("cmd").asStr()
        VodItem(
            id = id,
            name = name,
            poster = info?.get("screenshot").asStr() ?: info?.get("cover").asStr(),
            categoryId = "",
            containerExtension = null,
            plot = info?.get("description").asStr() ?: info?.get("plot").asStr(),
            year = info?.get("year").asStr(),
            genre = info?.get("genre").asStr(),
            rating = info?.get("rating").asStr(),
            streamUrl = resolveUrl(cmd) ?: "", // resolveUrl may need create_link with cmd
        )
    }

    // ---- Series ------------------------------------------------------------

    override suspend fun getSeriesCategories(): List<Category> = withContext(Dispatchers.IO) {
        ensureAuth()
        val genres = callArray("get_serial_genres")
        buildList {
            add(Category(ALL, "Todos"))
            genres.forEach {
                val id = it["id"].asStr() ?: return@forEach
                add(Category(id, it["title"].asStr() ?: it["name"].asStr() ?: id))
            }
        }
    }

    override suspend fun getSeries(categoryId: String?): List<SeriesItem> =
        withContext(Dispatchers.IO) {
            ensureAuth()
            val raw = callArray(
                "get_serial_list",
                mapOf("genre" to if (categoryId == ALL) null else categoryId, "fav" to "0")
            )
            raw.mapNotNull { s ->
                val id = s["id"].asStr() ?: return@mapNotNull null
                SeriesItem(
                    id = id,
                    name = s["name"].asStr() ?: return@mapNotNull null,
                    poster = s["screenshot"].asStr() ?: s["logo"].asStr(),
                    categoryId = categoryId ?: ALL,
                    plot = null,
                    year = null,
                    genre = null,
                    rating = null,
                )
            }
        }

    override suspend fun getSeriesInfo(id: String): SeriesDetail = withContext(Dispatchers.IO) {
        ensureAuth()
        val root = raw("get_serial_info", id = id)
        val data = (root["js"] ?: root).asObj()
        val info = data?.get("serial_info").asObj() ?: data?.get("data").asObj()
        val base = SeriesItem(
            id = id,
            name = info?.get("name").asStr() ?: info?.get("title").asStr() ?: "",
            poster = info?.get("screenshot").asStr() ?: info?.get("cover").asStr(),
            categoryId = "",
            plot = info?.get("description").asStr() ?: info?.get("plot").asStr(),
            year = info?.get("year").asStr(),
            genre = info?.get("genre").asStr(),
            rating = info?.get("rating").asStr(),
        )
        val seasonsJson = data?.get("seasons").asArr().orEmpty()
        val seasons = seasonsJson.mapNotNull { seasonEl ->
            val seasonObj = seasonEl.asObj() ?: return@mapNotNull null
            val seasonNum = seasonObj["id"].asInt() ?: seasonObj["season_number"].asInt() ?: 0
            val episodesJson = seasonObj["episodes"].asArr().orEmpty()
            val episodes = episodesJson.mapNotNull { epEl ->
                val epObj = epEl.asObj() ?: return@mapNotNull null
                val epId = epObj["id"].asStr() ?: return@mapNotNull null
                Episode(
                    id = epId,
                    seasonNum = seasonNum,
                    episodeNum = epObj["series_number"].asInt() ?: epObj["episode_number"].asInt(),
                    title = epObj["name"].asStr() ?: epObj["title"].asStr(),
                    poster = epObj["screenshot"].asStr() ?: epObj["movie_image"].asStr(),
                    plot = epObj["description"].asStr() ?: epObj["plot"].asStr(),
                    containerExtension = null,
                    streamUrl = resolveUrl(epObj["cmd"].asStr()) ?: "",
                    duration = null,
                )
            }
            seasonNum to episodes
        }.toMap()

        SeriesDetail(info = base, seasons = seasons)
    }

    // ---- EPG ---------------------------------------------------------------

    override suspend fun getEpgNowNext(epgId: String): EpgNowNext = withContext(Dispatchers.IO) {
        ensureAuth()
        val period = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val root = runCatching {
            raw("get_epg_info", chId = epgId, period = period)
        }.getOrElse { return@withContext EpgNowNext(null, null) }
        val data = (root["js"] ?: root).asObj()
        val arr = data?.get("data").asArr() ?: root["js"].asArr()
        val programs = arr.orEmpty().mapNotNull { el ->
            val o = el.asObj() ?: return@mapNotNull null
            val title = o["t_title"].asStr() ?: o["title"].asStr() ?: return@mapNotNull null
            val startMin = o["t_time"].asStr() // "HH:MM"
            val start = parseEpgTime(startMin) ?: return@mapNotNull null
            EpgProgram(
                title = title,
                startEpoch = start,
                endEpoch = start + 3600, // unknown duration; assume 1h window
                description = o["t_descr"].asStr() ?: o["description"].asStr(),
            )
        }.sortedBy { it.startEpoch }

        val now = System.currentTimeMillis() / 1000
        val current = programs.firstOrNull { it.startEpoch <= now && it.endEpoch > now }
            ?: programs.firstOrNull { it.startEpoch > now }
        val next = programs.firstOrNull { it.startEpoch > now && it !== current }
        EpgNowNext(current, next)
    }

    // ---- internals ---------------------------------------------------------

    private suspend fun callArray(action: String, params: Map<String, String?> = emptyMap()): List<JsonObject> {
        ensureAuth()
        val root = raw(
            action = action,
            genre = params["genre"],
            fav = params["fav"]?.toIntOrNull(),
            id = params["id"],
            chId = params["ch_id"],
            sort = params["sort"],
        )
        val js = root["js"] ?: root
        val arr = js.asArr()
            ?: js.asObj()?.get("data").asArr()
            ?: js.asObj()?.get("items").asArr()
            ?: emptyList()
        return arr.mapNotNull { it.asObj() }
    }

    /** Turn a Stalker `cmd` into a directly playable URL. */
    private suspend fun resolveUrl(cmd: String?): String = withContext(Dispatchers.IO) {
        if (cmd.isNullOrBlank()) return@withContext ""
        val direct = extractUrl(cmd)
        if (direct.isNotBlank()) return@withContext direct
        // Ask the portal to mint a real stream link.
        runCatching {
            val root = raw("create_link", cmd = cmd)
            val js = root["js"] ?: root
            when {
                js is JsonPrimitive -> js.contentOrNull.orEmpty()
                js is JsonObject -> js["cmd"].asStr() ?: js["data"].asStr().orEmpty()
                else -> ""
            }
        }.getOrDefault("")
    }

    private fun extractUrl(cmd: String): String {
        val idx = cmd.indexOf("http", ignoreCase = true)
        return if (idx >= 0) cmd.substring(idx).trim() else ""
    }

    private fun parseEpgTime(hhmm: String?): Long? {
        if (hhmm == null) return null
        val parts = hhmm.split(":")
        if (parts.size < 2) return null
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, parts[0].toIntOrNull() ?: return null)
        cal.set(java.util.Calendar.MINUTE, parts[1].toIntOrNull() ?: 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis / 1000
    }

    companion object {
        const val ALL = "__all__"
    }
}

// ---- JsonElement accessors ------------------------------------------------

private fun JsonElement?.asObj(): JsonObject? = this as? JsonObject
private fun JsonElement?.asArr(): JsonArray? = this as? JsonArray
private fun JsonElement?.asStr(): String? {
    val p = this as? JsonPrimitive ?: return null
    return if (p.isString) p.content else p.toString().trim('"')
}
private fun JsonElement?.asInt(): Int? {
    val p = this as? JsonPrimitive ?: return null
    return p.content.toIntOrNull()
}
