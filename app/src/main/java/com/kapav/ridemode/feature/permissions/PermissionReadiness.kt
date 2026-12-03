package com.kapav.ridemode.feature.permissions

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kapav.ridemode.feature.ride.RideSession

internal fun readRideAccess(context: Context, listenerGranted: Boolean): List<AccessCheck> {
    fun granted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    val fine = granted(Manifest.permission.ACCESS_FINE_LOCATION)
    val manager = context.getSystemService(NotificationManager::class.java)
    val channelEnabled = Build.VERSION.SDK_INT < 26 || manager.getNotificationChannel(RideSession.NOTIFICATION_CHANNEL_ID)
        ?.importance != NotificationManager.IMPORTANCE_NONE
    return buildList {
        add(AccessCheck(RideAccess.LOCATION, fine, !fine && granted(Manifest.permission.ACCESS_COARSE_LOCATION)))
        add(AccessCheck(RideAccess.NOTIFICATION_ACCESS, listenerGranted))
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
            add(AccessCheck(RideAccess.DIRECT_CALL, granted(Manifest.permission.CALL_PHONE)))
            add(AccessCheck(RideAccess.CALL_LOG, granted(Manifest.permission.READ_CALL_LOG)))
        }
        add(AccessCheck(RideAccess.RIDE_NOTIFICATIONS, NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            channelEnabled && (Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS))))
    }
}

internal fun openRideAccessSettings(activity: Activity, access: RideAccess) {
    when (access) {
        RideAccess.NOTIFICATION_ACCESS -> openNotificationListenerSettings(activity)
        RideAccess.RIDE_NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= 26) openAccessSettings(activity,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName))
            else openAccessSettings(activity)
        else -> openAccessSettings(activity)
    }
}
