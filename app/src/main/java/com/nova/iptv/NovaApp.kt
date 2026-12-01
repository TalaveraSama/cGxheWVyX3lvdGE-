package com.nova.iptv

import android.app.Application

class NovaApp : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
    }

    companion object {
        lateinit var instance: NovaApp
            private set
    }
}
