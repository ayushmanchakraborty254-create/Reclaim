package app.reclaim.focus.service

import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Silences non-essential notifications during active focus sessions
 * when Ultra Focus -> Block Notifications is enabled.
 */
class ReClaimNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (posted.packageName == packageName) return
        if (posted.isOngoing) return

        val prefs = getSharedPreferences("reclaim_local_store", Context.MODE_PRIVATE)
        val sessionActive = prefs.getBoolean("session_active_flag", false)
        val sessionPaused = prefs.getBoolean("session_paused_flag", false)
        val blockNotifs = prefs.getBoolean("ultra_block_notifications", false)

        if (sessionActive && !sessionPaused && blockNotifs) {
            runCatching { cancelNotification(posted.key) }
        }
    }
}
