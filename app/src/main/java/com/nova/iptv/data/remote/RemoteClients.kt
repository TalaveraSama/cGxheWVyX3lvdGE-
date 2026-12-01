package com.nova.iptv.data.remote

import com.nova.iptv.data.model.Playlist

/** Build the right [PortalClient] implementation for a [Playlist]. */
fun buildPortalClient(playlist: Playlist): PortalClient = when (playlist.type) {
    com.nova.iptv.data.model.PortalType.XTREAM -> XtreamClient(playlist)
    com.nova.iptv.data.model.PortalType.M3U -> M3uClient(playlist)
    com.nova.iptv.data.model.PortalType.STALKER -> StalkerClient(playlist)
}
