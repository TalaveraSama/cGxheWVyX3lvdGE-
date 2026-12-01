package com.nova.iptv.data.model

import kotlinx.serialization.Serializable

/**
 * Supported IPTV portal protocols.
 * - XTREAM: Xtream Codes / XUI.One panel API (player_api.php).
 * - M3U:     plain M3U/M3U8 playlist URL.
 * - STALKER: Infomir Stalker Middleware / MAG portal (load.php).
 */
enum class PortalType {
    XTREAM,
    M3U,
    STALKER;

    val label: String
        get() = when (this) {
            XTREAM -> "Xtream Codes / XUI"
            M3U -> "M3U Playlist"
            STALKER -> "Stalker / MAG"
        }
}

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val type: PortalType,

    // Xtream Codes / XUI
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",

    // Stalker / MAG portal
    val portalUrl: String = "",
    val macAddress: String = "",
    val serialNumber: String = "",
    val deviceId: String = "",

    // M3U
    val m3uUrl: String = "",

    val addedAt: Long = 0L,
)
