package com.stride.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.stride.app.worker.DayRolloverWorker
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import javax.inject.Inject
import org.osmdroid.config.Configuration as OsmConfiguration

@HiltAndroidApp
class StrideApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        configureMap()
        DayRolloverWorker.schedule(this)
    }

    private fun configureMap() {
        val config = OsmConfiguration.getInstance()
        config.userAgentValue = packageName
        val base = File(cacheDir, "osmdroid")
        config.osmdroidBasePath = base
        config.osmdroidTileCache = File(base, "tiles")
    }
}
