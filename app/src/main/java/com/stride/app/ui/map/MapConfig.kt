package com.stride.app.ui.map

import android.content.Context
import java.io.File
import org.osmdroid.config.Configuration

// Map tile settings are prepared when the first map opens and not at app start
object MapConfig {
    private var ready = false

    @Synchronized
    fun ensure(context: Context) {
        if (ready) return
        val app = context.applicationContext
        val config = Configuration.getInstance()
        config.userAgentValue = app.packageName
        val base = File(app.cacheDir, "osmdroid")
        config.osmdroidBasePath = base
        config.osmdroidTileCache = File(base, "tiles")
        ready = true
    }
}
