package com.stride.app.service

import android.app.Notification
import android.app.Service
import android.os.Build
import android.util.Log

private const val TAG = "StrideForeground"

// Promotes a service to foreground and returns false when the system refuses
// Android 14 and above needs the service type and older versions read it from the manifest
internal fun Service.startForegroundSafely(
    notificationId: Int,
    notification: Notification,
    serviceType: Int
): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(notificationId, notification, serviceType)
        } else {
            startForeground(notificationId, notification)
        }
        true
    } catch (error: IllegalStateException) {
        Log.e(TAG, "Foreground start not allowed", error)
        false
    } catch (error: SecurityException) {
        Log.e(TAG, "Foreground start missing permission", error)
        false
    }
}
