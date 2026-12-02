package app.nim.launcher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class NimNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        refresh()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    override fun onListenerDisconnected() {
        publish(emptyMap())
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        publish(emptyMap())
        super.onDestroy()
    }

    private fun refresh() {
        val notifications = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        val counts = notifications.groupBy { it.packageName }.mapValues { (_, entries) ->
            val individualCount = entries.count {
                it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
            }
            val reportedCount = entries.maxOfOrNull { it.notification.number.coerceAtLeast(0) } ?: 0
            maxOf(individualCount, reportedCount).coerceAtMost(999)
        }.filterValues { it > 0 }
        publish(counts)
    }

    private fun publish(value: Map<String, Int>) {
        _counts.value = value
    }

    companion object {
        private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

        fun hasAccess(context: Context): Boolean {
            val component = ComponentName(context, NimNotificationListenerService::class.java)
            return context.getSystemService(android.app.NotificationManager::class.java)
                .isNotificationListenerAccessGranted(component)
        }
    }
}
