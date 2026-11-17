package com.stride.app.widget

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

// Redraws the home screen widget and limits how often so the battery is not wasted
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var lastUpdate = 0L

    suspend fun refresh(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && lastUpdate != 0L && now - lastUpdate < MIN_INTERVAL_MILLIS) return
        lastUpdate = now
        try {
            StrideWidget().updateAll(context)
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
