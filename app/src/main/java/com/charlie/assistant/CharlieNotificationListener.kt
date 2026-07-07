package com.charlie.assistant

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Permite a Charlie leer las notificaciones activas del sistema.
 * El usuario debe activarlo en:
 * Ajustes > Apps > Acceso especial > Acceso a notificaciones > Charlie
 */
class CharlieNotificationListener : NotificationListenerService() {

    companion object {
        var activeNotifications: List<StatusBarNotification> = emptyList()
            private set
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeNotifications = activeNotifications()?.toList() ?: emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        activeNotifications = activeNotifications() ?: emptyList()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        activeNotifications = activeNotifications() ?: emptyList()
    }
}
