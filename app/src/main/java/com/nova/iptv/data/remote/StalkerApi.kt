package com.nova.iptv.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Infomir Stalker Middleware / MAG portal API (load.php).
 * Implemented with one flexible endpoint because the protocol reuses the same
 * script with different `action` values, and the response shape varies between
 * providers. Returns the raw body so the client can parse it defensively.
 */
interface StalkerApi {

    @GET("load.php")
    suspend fun call(
        @Query("type") type: String = "stb",
        @Query("action") action: String,
        @Query("token") token: String = "",
        @Query("mac") mac: String = "",
        @Query("JsHttpRequest") jsRequest: String = "1-xml",
        @Query("category") category: String? = null,
        @Query("genre") genre: String? = null,
        @Query("ch_id") chId: String? = null,
        @Query("period") period: String? = null,
        @Query("sort") sort: String? = null,
        @Query("fav") fav: Int? = null,
        @Query("p") p: Int? = null,
        @Query("cmd") cmd: String? = null,
        @Query("id") id: String? = null,
        @Query("series") series: String? = null,
        @Query("season") season: String? = null,
    ): ResponseBody
}
