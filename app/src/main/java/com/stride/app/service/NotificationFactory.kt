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
import com.stride.app.domain.model.ActivityType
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
    // Recreate formatter for locale changes
    private fun numberFormat(): NumberFormat = NumberFormat.getIntegerInstance()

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
        val title = context.getString(R.string.notif_steps_starting_title)
        val body = context.getString(R.string.notif_steps_starting_text)
        return base(Constants.STEP_CHANNEL_ID)
            .setSubText(context.getString(R.string.widget_steps_label))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .build()
    }

    fun buildStepNotification(steps: Int, goal: Int): Notification {
        val safeGoal = goal.coerceAtLeast(1)
        val safeSteps = steps.coerceAtLeast(0)
        val percent = ((safeSteps.toLong() * 100L) / safeGoal).toInt()
        val title = context.getString(R.string.notif_steps_title, numberFormat().format(safeSteps))
        val body = context.getString(R.string.notif_steps_text, percent, numberFormat().format(safeGoal))

        return base(Constants.STEP_CHANNEL_ID)
            .setSubText(context.getString(R.string.widget_steps_label))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setProgress(safeGoal, safeSteps.coerceAtMost(safeGoal), false)
            .setShowWhen(true)
            .build()
    }

    fun buildGoalNotification(steps: Int, streak: Int = 0): Notification {
        val baseBody = context.getString(R.string.notif_goal_text, numberFormat().format(steps))
        val streakSuffix = if (streak > 0) {
            "  ·  " + context.getString(R.string.widget_streak, Formatters.number(streak))
        } else {
            ""
        }
        val fullBody = baseBody + streakSuffix

        return NotificationCompat.Builder(context, Constants.GOAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_steps)
            .setColor(context.getColor(R.color.ic_launcher_background))
            .setSubText(context.getString(R.string.widget_title))
            .setContentTitle(context.getString(R.string.notif_goal_title))
            .setContentText(fullBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setShowWhen(true)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent())
            .build()
    }

    // Build route tracking notification
    fun buildRouteNotification(activity: Activity?, units: UnitSystem, nowMillis: Long): Notification {
        val typeName = context.getString((activity?.type ?: ActivityType.WALK).labelRes())
        val paused = activity?.isPaused == true
        val distanceText = Formatters.distanceValue(activity?.distanceMeters ?: 0.0, units) + " " +
                context.getString(if (units == UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi)
        val title = context.getString(
            if (paused) R.string.notif_route_paused else R.string.notif_route_recording,
            typeName
        )
        val body = context.getString(R.string.notif_route_text, distanceText)

        val builder = base(Constants.ROUTE_CHANNEL_ID)
            .setSubText(typeName)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))

        if (activity != null && !paused) {
            builder.setShowWhen(true)
                .setUsesChronometer(true)
                .setWhen(nowMillis - activity.elapsedMillis(nowMillis))
        }
        if (activity != null) {
            if (paused) {
                builder.addAction(
                    serviceAction(RouteTrackingService.ACTION_RESUME, R.string.notif_action_resume, 11)
                )
            } else {
                builder.addAction(
                    serviceAction(RouteTrackingService.ACTION_PAUSE, R.string.notif_action_pause, 12)
                )
            }
            builder.addAction(
                serviceAction(RouteTrackingService.ACTION_FINISH, R.string.notif_action_finish, 13)
            )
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
            .setColor(context.getColor(R.color.ic_launcher_background))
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