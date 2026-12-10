package com.fluidisland.app

import android.app.Application
import com.fluidisland.app.data.prefs.ConfigDataStore

class FluidIslandApp : Application() {
    lateinit var configDataStore: ConfigDataStore
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        configDataStore = ConfigDataStore(applicationContext)
    }

    companion object {
        lateinit var instance: FluidIslandApp
            private set
    }
}
