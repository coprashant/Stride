package com.stride.app

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.core.locale.AppLocale
import com.stride.app.data.health.HealthSyncScheduler
import com.stride.app.data.local.db.StrideDatabase
import com.stride.app.data.local.prefs.StridePreferences
import com.stride.app.worker.DayRolloverWorker
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class StrideApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var dispatchers: DispatcherProvider

    // Lazy so these are built on the background thread that warms them up
    @Inject
    lateinit var preferences: Lazy<StridePreferences>

    @Inject
    lateinit var database: Lazy<StrideDatabase>

    @Inject
    lateinit var healthSyncScheduler: Lazy<HealthSyncScheduler>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    // The saved language is applied before anything reads a string
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        warmUp()
    }

    // Slow setup runs beside the first screen instead of in front of it
    // Saved settings and the database are opened early so the first frame gets its data sooner
    private fun warmUp() {
        val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
        scope.launch { quietly("settings") { preferences.get().currentSettings() } }
        scope.launch { quietly("database") { database.get().openHelper.writableDatabase } }
        scope.launch { quietly("rollover") { DayRolloverWorker.schedule(this@StrideApplication) } }
        scope.launch { quietly("health sync") { healthSyncScheduler.get().schedulePeriodicIfEnabled() } }
    }

    private inline fun quietly(name: String, block: () -> Unit) {
        try {
            block()
        } catch (error: Exception) {
            Log.w(TAG, "Warm up of $name failed", error)
        }
    }

    private companion object {
        const val TAG = "StrideApplication"
    }
}
