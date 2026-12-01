package com.nova.iptv.data.remote

import com.nova.iptv.data.model.domain.*

/**
 * Unified portal contract. Every supported backend (Xtream, Stalker, M3U)
 * implements this so the UI never needs to know which protocol it is talking to.
 */
interface PortalClient {

    /** Human readable name of the connected portal. */
    val portalName: String

    /** Verify the credentials/URL work. Throws [PortalException] on failure. */
    suspend fun testConnection()

    suspend fun getLiveCategories(): List<Category>
    suspend fun getLiveStreams(categoryId: String?): List<LiveChannel>

    suspend fun getVodCategories(): List<Category>
    suspend fun getVodStreams(categoryId: String?): List<VodItem>
    suspend fun getVodInfo(id: String): VodItem

    suspend fun getSeriesCategories(): List<Category>
    suspend fun getSeries(categoryId: String?): List<SeriesItem>
    suspend fun getSeriesInfo(id: String): SeriesDetail

    /** Now/next EPG for a channel. Empty result is allowed (not all portals expose it). */
    suspend fun getEpgNowNext(epgId: String): EpgNowNext
}

class PortalException(message: String, cause: Throwable? = null) : Exception(message, cause)
