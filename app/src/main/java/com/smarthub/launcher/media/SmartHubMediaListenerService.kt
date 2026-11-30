package com.smarthub.launcher.media

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.smarthub.launcher.SmartHubApplication

/**
 * Lightweight NotificationListenerService required by Android's [android.media.session.MediaSessionManager]
 * to observe and control active Spotify, YouTube Music, and other media playback sessions.
 */
class SmartHubMediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        (application as? SmartHubApplication)?.mediaRepository?.onNotificationListenerConnected()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        (application as? SmartHubApplication)?.mediaRepository?.refreshAccessAndSessions()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // MediaSessionManager callbacks handle real-time playback updates; no extra work needed here.
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = Unit

    companion object {
        fun componentName(context: Context): ComponentName {
            return ComponentName(context, SmartHubMediaListenerService::class.java)
        }

        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val target = componentName(context).flattenToString()
            return enabled.split(":").any { entry ->
                entry.equals(target, ignoreCase = true) ||
                    entry.contains(context.packageName, ignoreCase = true)
            }
        }
    }
}
