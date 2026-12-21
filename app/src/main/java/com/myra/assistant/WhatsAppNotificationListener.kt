package com.myra.assistant

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlin.concurrent.thread

class WhatsAppNotificationListener : NotificationListenerService() {
    private val lastReply = HashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return
        val keys = ApiKeyManager(this)
        if (!keys.autoReply) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)) return
        val action = n.actions?.firstOrNull { !it.remoteInputs.isNullOrEmpty() } ?: return
        val now = System.currentTimeMillis()
        if (now - (lastReply[sbn.key] ?: 0L) < 5 * 60_000L) return
        lastReply[sbn.key] = now
        // Fixed reply: your contacts' messages are not sent to any AI service.
        val text = "I'm busy right now, will reply soon. (auto-reply)"
        thread {
            runCatching {
                val inputs = action.remoteInputs
                val results = Bundle()
                inputs.forEach { results.putCharSequence(it.resultKey, text) }
                val intent = Intent()
                RemoteInput.addResultsToIntent(inputs, intent, results)
                action.actionIntent.send(this, 0, intent)
            }
        }
    }
}
