package com.example.spameclipse

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName ?: return
        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString()?.trim() ?: ""

        // Skip blank notifications
        if (text.isEmpty() && title.isEmpty()) {
            return
        }

        // Skip system packages
        val skipPackages = listOf(
            "com.android.systemui",
            "com.google.android.gms",
            "com.android.phone"
        )
        if (packageName in skipPackages) {
            return
        }

        // Special handling for WhatsApp - only save unknown numbers
        if (packageName == "com.whatsapp" || packageName == "com.whatsapp.w4b") {
            // Check if it's from a saved contact or unknown number
            // Unknown numbers typically show as "+1234567890" or just numbers in title
            val isUnknownNumber = title.matches(Regex("^[+\\d\\s()-]+$")) ||
                    title.contains("+") ||
                    title.all { it.isDigit() || it in "+- ()" }

            if (!isUnknownNumber) {
                Log.d("NotifListener", "⏭️ Skipping WhatsApp from saved contact: $title")
                return
            }
            Log.d("NotifListener", "⚠️ WhatsApp from unknown number: $title")
        }

        // Debounce duplicates
        val now = System.currentTimeMillis()
        if (text == lastText && (now - lastTime < 20_000)) {
            return
        }
        lastText = text
        lastTime = now

        // Skip media notifications
        val lower = "$title $text".lowercase()
        if (lower.contains("playing") || lower.contains("paused") || lower.contains("track")) {
            return
        }

        // Save notification
        scope.launch {
            try {
                val entity = NotificationEntity(
                    id = 0,
                    title = title,
                    text = text,
                    label = "",
                    score = 0
                )

                AppDatabase.getDatabase(applicationContext)
                    .notificationDao()
                    .insertNotification(entity)

                Log.d("NotifListener", "✅ Saved: $packageName - $title")
            } catch (e: Exception) {
                Log.e("NotifListener", "Error saving", e)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Optional
    }

    companion object {
        private var lastText: String? = null
        private var lastTime: Long = 0
    }
}