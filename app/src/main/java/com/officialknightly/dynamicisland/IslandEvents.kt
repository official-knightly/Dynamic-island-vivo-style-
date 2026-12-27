package com.officialknightly.dynamicisland

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.media.session.MediaSession

data class IslandEvent(val kind: String, val title: String, val detail: String, val value: String)

class IslandEvents : NotificationListenerService() {
    private val active = linkedMapOf<String, IslandEvent>()
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val detail = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val kind = when {
            n.category == Notification.CATEGORY_CALL -> "Call"
            n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION) -> "Music"
            else -> return
        }
        active.remove(sbn.key)
        active[sbn.key] = IslandEvent(kind, title.ifBlank { if (kind == "Call") "Call in progress" else "Now playing" }, detail, if (kind == "Call") "●" else "♫")
        publish()
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (active.remove(sbn.key) != null) publish()
    }
    override fun onListenerDisconnected() {
        active.clear()
        current = null
        changed?.invoke()
        super.onListenerDisconnected()
    }
    private fun publish() {
        current = active.values.lastOrNull { it.kind == "Call" } ?: active.values.lastOrNull()
        changed?.invoke()
    }
    companion object {
        @Volatile var current: IslandEvent? = null
        var changed: (() -> Unit)? = null
    }
}
