package com.charlie.assistant

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class CharlieNotificationListener : NotificationListenerService() {

    companion object {
        var cachedNotifications: List<StatusBarNotification> = emptyList()
            private set
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        cachedNotifications = activeNotifications?.toList() ?: emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        cachedNotifications = activeNotifications?.toList() ?: emptyList()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        cachedNotifications = activeNotifications?.toList() ?: emptyList()
    }
}
