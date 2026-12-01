package com.nova.iptv.ui.viewmodel

import android.app.Application
import com.nova.iptv.NovaApp
import com.nova.iptv.data.repository.PortalRepository

val Application.repository: PortalRepository
    get() = (this as NovaApp).container.repository
