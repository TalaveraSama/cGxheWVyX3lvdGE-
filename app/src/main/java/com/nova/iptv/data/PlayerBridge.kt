package com.nova.iptv.data

import com.nova.iptv.data.model.domain.Playable

/**
 * Tiny singleton that carries the item to be played from a list screen into the
 * full-screen player, avoiding URL encoding inside navigation routes.
 */
object PlayerBridge {
    var current: Playable? = null
}
