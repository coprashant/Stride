package com.stride.app.ui.health

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

object HealthConnectIntents {

    private const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
    private const val SETTINGS_ACTION = "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"
    private const val FRAMEWORK_SETTINGS_ACTION = "android.health.connect.action.HEALTH_HOME_SETTINGS"

    // Opens the Health Connect app where the user can manage access and delete data
    fun openHealthConnect(context: Context) {
        launch(context, Intent(if (Build.VERSION.SDK_INT >= 34) FRAMEWORK_SETTINGS_ACTION else SETTINGS_ACTION))
    }

    // Opens the store page that installs or updates Health Connect
    fun openStore(context: Context) {
        val market = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
        ).setPackage("com.android.vending")
        if (!launch(context, market)) {
            launch(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE"))
            )
        }
    }

    private fun launch(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (error: ActivityNotFoundException) {
        false
    }
}
