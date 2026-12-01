package com.nova.iptv.data.model.domain

/** A playlist category (live genre, VOD genre, series genre, M3U group...). */
data class Category(
    val id: String,
    val name: String,
)

/** A live TV channel. */
data class LiveChannel(
    val id: String,
    val name: String,
    val logo: String?,
    val epgId: String?,
    val categoryId: String,
    val streamUrl: String,
)

/** A movie / VOD item. */
data class VodItem(
    val id: String,
    val name: String,
    val poster: String?,
    val categoryId: String,
    val containerExtension: String?,
    val plot: String?,
    val year: String?,
    val genre: String?,
    val rating: String?,
    val streamUrl: String,
)

/** A series entry (a show, not an episode). */
data class SeriesItem(
    val id: String,
    val name: String,
    val poster: String?,
    val categoryId: String,
    val plot: String?,
    val year: String?,
    val genre: String?,
    val rating: String?,
)

/** One playable episode of a series. */
data class Episode(
    val id: String,
    val seasonNum: Int,
    val episodeNum: Int?,
    val title: String?,
    val poster: String?,
    val plot: String?,
    val containerExtension: String?,
    val streamUrl: String,
    val duration: String?,
)

/** Full series detail: base info + episodes grouped by season number. */
data class SeriesDetail(
    val info: SeriesItem,
    val seasons: Map<Int, List<Episode>>,
)

/** A single EPG programme. */
data class EpgProgram(
    val title: String,
    val startEpoch: Long,
    val endEpoch: Long,
    val description: String?,
)

/** Now/next EPG for a channel. */
data class EpgNowNext(
    val now: EpgProgram?,
    val next: EpgProgram?,
)

enum class PlayableType { LIVE, VOD, SERIES }

/** Something the player can actually play. */
data class Playable(
    val title: String,
    val url: String,
    val logo: String? = null,
    val type: PlayableType = PlayableType.LIVE,
)
