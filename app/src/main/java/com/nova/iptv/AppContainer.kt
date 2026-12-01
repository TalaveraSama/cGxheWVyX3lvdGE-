package com.nova.iptv

import android.app.Application
import com.nova.iptv.data.local.PlaylistStore
import com.nova.iptv.data.repository.PortalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manual dependency container (no DI framework) holding the singleton
 * repositories used across the app.
 */
class AppContainer(private val app: Application) {

    val playlistStore = PlaylistStore(app)
    val repository = PortalRepository(playlistStore)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch { repository.bootstrap() }
    }
}
