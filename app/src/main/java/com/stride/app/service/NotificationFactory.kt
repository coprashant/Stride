package com.stride.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.stride.app.MainActivity
import com.stride.app.R
import com.stride.app.core.Constants
import com.stride.app.domain.model.Activity
import com.stride.app.domain.model.UnitSystem
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.format.labelRes
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.NumberFormat
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationFactory @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val numberFormat: NumberFormat = NumberFormat.getIntegerInstance()

    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val stepChannel = NotificationChannel(
            Constants.STEP_CHANNEL_ID,
            context.getString(R.string.channel_steps_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_steps_desc)
            setShowBadge(false)
        }

        val routeChannel = NotificationChannel(
            Constants.ROUTE_CHANNEL_ID,
            context.getString(R.string.channel_route_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_route_desc)
            setShowBadge(false)
        }

        val goalChannel = NotificationChannel(
            Constants.GOAL_CHANNEL_ID,
            context.getString(R.string.channel_goals_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_goals_desc)
        }

        manager.createNotificationChannels(listOf(stepChannel, routeChannel, goalChannel))
    }

    fun buildStartingNotification(): Notification {
        return base(Constants.STEP_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notif_steps_starting_title))
            .setContentText(context.getString(R.string.notif_steps_starting_text))
            .build()
    }

    fun buildStepNotification(steps: Int, goal: Int): Notification {
        val safeGoal = goal.coerceAtLeast(1)
        val percent = ((steps.toLong() * 100L) / safeGoal).toInt()
        return base(Constants.STEP_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notif_steps_title, numberFormat.format(steps)))
            .setContentText(
                context.getString(R.string.notif_steps_text, percent, numberFormat.format(safeGoal))
            )
            .setProgress(safeGoal, steps.coerceIn(0, safeGoal), false)
            .build()
    }

    fun buildGoalNotification(steps: Int): Notification {
        return NotificationCompat.Builder(context, Constants.GOAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_steps)
            .setContentTitle(context.getString(R.string.notif_goal_title))
            .setContentText(context.getString(R.string.notif_goal_text, numberFormat.format(steps)))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent())
            .build()
    }

    // Recording notification with a running timer and pause and finish buttons
    fun buildRouteNotification(activity: Activity?, units: UnitSystem, nowMillis: Long): Notification {
        val typeName = context.getString((activity?.type ?: com.stride.app.domain.model.ActivityType.WALK).labelRes())
        val paused = activity?.isPaused == true
        val distanceText = Formatters.distanceValue(activity?.distanceMeters ?: 0.0, units) + " " +
            context.getString(if (units == UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi)

        val builder = base(Constants.ROUTE_CHANNEL_ID)
            .setContentTitle(
                context.getString(
                    if (paused) R.string.notif_route_paused else R.string.notif_route_recording,
                    typeName
                )
            )
            .setContentText(context.getString(R.string.notif_route_text, distanceText))

        if (activity != null && !paused) {
            builder.setShowWhen(true)
                .setUsesChronometer(true)
                .setWhen(nowMillis - activity.elapsedMillis(nowMillis))
        }
        if (activity != null) {
            if (paused) {
                builder.addAction(serviceAction(RouteTrackingService.ACTION_RESUME, R.string.notif_action_resume, 11))
            } else {
                builder.addAction(serviceAction(RouteTrackingService.ACTION_PAUSE, R.string.notif_action_pause, 12))
            }
            builder.addAction(serviceAction(RouteTrackingService.ACTION_FINISH, R.string.notif_action_finish, 13))
        }
        return builder.build()
    }

    private fun serviceAction(action: String, label: Int, requestCode: Int): NotificationCompat.Action {
        val intent = Intent(context, RouteTrackingService::class.java).setAction(action)
        val pending = PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Action.Builder(0, context.getString(label), pending).build()
    }

    private fun base(channelId: String): NotificationCompat.Builder {
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_steps)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
