package com.stride.app.widget

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Redraws the home screen widget and limits how often so the battery is not wasted
// A change that arrives inside the quiet period is not lost because one delayed redraw is queued
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastUpdate = 0L
    private var pending: Job? = null

    suspend fun refresh(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        val wait = MIN_INTERVAL_MILLIS - (now - lastUpdate)
        if (force || lastUpdate == 0L || wait <= 0L) {
            synchronized(this) {
                pending?.cancel()
                pending = null
            }
            draw()
            return
        }
        synchronized(this) {
            if (pending?.isActive == true) return
            pending = scope.launch {
                delay(wait)
                synchronized(this@WidgetUpdater) { pending = null }
                draw()
            }
        }
    }

    private suspend fun draw() {
        lastUpdate = SystemClock.elapsedRealtime()
        try {
            StrideWidget().updateAll(context)
            SmallStrideWidget().updateAll(context)
            LargeStrideWidget().updateAll(context)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Widget update failed", error)
        }
    }

    private companion object {
        const val TAG = "WidgetUpdater"
        const val MIN_INTERVAL_MILLIS = 60_000L
    }
}
