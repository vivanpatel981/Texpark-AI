package com.example.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class TexparkMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Received refreshed FCM registration token")
        NotificationHelper.saveFcmToken(applicationContext, token)
        NotificationHelper.syncFcmSubscriptions(applicationContext)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title
            ?: data["title"]
            ?: "Texpark AI"
        val body = message.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: return

        val rawChannel = data["channel"] ?: message.notification?.channelId
        val channelId = when (rawChannel) {
            NotificationHelper.CHANNEL_DAILY_STREAK -> NotificationHelper.CHANNEL_DAILY_STREAK
            NotificationHelper.CHANNEL_STUDIO_ALERTS -> NotificationHelper.CHANNEL_STUDIO_ALERTS
            else -> NotificationHelper.CHANNEL_AI_UPDATES
        }

        NotificationHelper.showNotification(
            context = applicationContext,
            channelId = channelId,
            title = title,
            body = body
        )
    }

    companion object {
        private const val TAG = "TexparkMessagingService"
    }
}
