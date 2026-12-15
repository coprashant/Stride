package com.stride.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stride.app.core.date.AdDateProvider
import com.stride.app.service.ServiceLauncher
import com.stride.app.worker.DayRolloverWorker
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class BootReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootEntryPoint {
        fun serviceLauncher(): ServiceLauncher
        fun adDateProvider(): AdDateProvider
    }

    override fun onReceive(context: Context, intent: Intent) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            BootEntryPoint::class.java
        )

        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                // Tell running streams that the date may have changed
                // These actions are not allowed to start a foreground service so only the worker runs
                entryPoint.adDateProvider().refresh()
                DayRolloverWorker.runOnce(context)
            }
            else -> {
                // Boot and app update are allowed to start the service
                // The launcher handles a blocked start without crashing
                entryPoint.serviceLauncher().startStepTracking()
            }
        }
        DayRolloverWorker.schedule(context)
    }
}
