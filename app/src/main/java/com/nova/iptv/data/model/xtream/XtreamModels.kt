package com.nova.iptv.data.model.xtream

import kotlinx.serialization.Serializable

@Serializable
data class XcAuthResponse(
    val user_info: XcUserInfo = XcUserInfo(),
    val server_info: XcServerInfo? = null,
)

@Serializable
data class XcUserInfo(
    val username: String? = null,
    val password: String? = null,
    val auth: Int? = null,
    val status: String? = null,
    val exp_date: String? = null,
    val message: String? = null,
    val max_connections: Int? = null,
    val active_cons: Int? = null,
    val created_at: String? = null,
    val trial_exp_date: String? = null,
)

@Serializable
data class XcServerInfo(
    val url: String? = null,
    val port: String? = null,
    val https_port: String? = null,
    val server_protocol: String? = null,
    val rtmp_port: String? = null,
    val timezone: String? = null,
    val timestamp_now: Long? = null,
)

@Serializable
data class XcCategory(
    val category_id: String = "",
    val category_name: String = "",
    val parent_id: Int? = null,
)

@Serializable
data class XcLiveStream(
    val num: Int? = null,
    val name: String = "",
    val stream_id: Int = 0,
    val stream_type: String? = null,
    val category_id: String? = null,
    val epg_channel_id: String? = null,
    val stream_icon: String? = null,
    val added: String? = null,
    val is_adult: Int? = null,
    val tv_archive: Int? = null,
    val tv_archive_duration: Int? = null,
    val direct_source: String? = null,
    val custom_sid: String? = null,
    val allowed_countries: List<String>? = null,
)

@Serializable
data class XcVod(
    val num: Int? = null,
    val name: String = "",
    val stream_id: Int = 0,
    val stream_type: String? = null,
    val category_id: String? = null,
    val cover: String? = null,
    val container_extension: String? = null,
    val added: String? = null,
    val rating: String? = null,
    val director: String? = null,
    val cast: String? = null,
    val plot: String? = null,
    val genre: String? = null,
    val releaseDate: String? = null,
    val youtube_trailer: String? = null,
    val episode_run_time: String? = null,
)

@Serializable
data class XcSeries(
    val num: Int? = null,
    val name: String = "",
    val series_id: Int = 0,
    val cover: String? = null,
    val plot: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val genre: String? = null,
    val releaseDate: String? = null,
    val rating: String? = null,
    val last_modified: String? = null,
    val category_id: String? = null,
    val youtube_trailer: String? = null,
)

@Serializable
data class XcVodInfoResponse(
    val info: XcVodInfoData? = null,
    val movie_data: XcVodMovieData? = null,
)

@Serializable
data class XcVodInfoData(
    val name: String? = null,
    val cover: String? = null,
    val movie_image: String? = null,
    val plot: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val genre: String? = null,
    val releaseDate: String? = null,
    val rating: String? = null,
    val youtube_trailer: String? = null,
    val duration_secs: Int? = null,
    val duration: String? = null,
)

@Serializable
data class XcVodMovieData(
    val stream_id: Int? = null,
    val name: String? = null,
    val container_extension: String? = null,
    val direct_source: String? = null,
)

@Serializable
data class XcSeriesInfoResponse(
    val info: XcSeriesInfoData? = null,
    val episodes: Map<String, Map<String, XcEpisode>>? = null,
    val seasons: List<XcSeason>? = null,
)

@Serializable
data class XcSeriesInfoData(
    val name: String? = null,
    val cover: String? = null,
    val plot: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val genre: String? = null,
    val releaseDate: String? = null,
    val rating: String? = null,
    val youtube_trailer: String? = null,
    val backdrop_path: List<String>? = null,
    val episode_run_time: String? = null,
    val category_id: String? = null,
)

@Serializable
data class XcEpisode(
    val id: String? = null,
    val episode_num: String? = null,
    val title: String? = null,
    val container_extension: String? = null,
    val info: XcEpisodeInfo? = null,
    val custom_sid: String? = null,
    val added: String? = null,
    val season: String? = null,
    val direct_source: String? = null,
)

@Serializable
data class XcEpisodeInfo(
    val name: String? = null,
    val overview: String? = null,
    val movie_image: String? = null,
    val releasedate: String? = null,
    val plot: String? = null,
    val duration_secs: Int? = null,
    val duration: String? = null,
    val rating: String? = null,
    val genre: String? = null,
    val director: String? = null,
    val cast: String? = null,
    val release_date: String? = null,
)

@Serializable
data class XcSeason(
    val air_date: String? = null,
    val episode_count: Int? = null,
    val id: Int? = null,
    val name: String? = null,
    val overview: String? = null,
    val poster_path: String? = null,
    val season_number: Int? = null,
)

@Serializable
data class XcEpgResponse(
    val epg_listings: List<XcEpgItem>? = null,
)

@Serializable
data class XcEpgItem(
    val id: String? = null,
    val epg_id: String? = null,
    val title: String? = null,
    val lang: String? = null,
    val start: String? = null,
    val end: String? = null,
    val description: String? = null,
    val channel_id: String? = null,
    val start_timestamp: String? = null,
    val stop_timestamp: String? = null,
)
