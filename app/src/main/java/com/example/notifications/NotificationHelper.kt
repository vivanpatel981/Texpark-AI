package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import java.util.concurrent.atomic.AtomicInteger

data class NotificationSettingsSnapshot(
    val pushEnabled: Boolean,
    val streakAlertsEnabled: Boolean,
    val aiAlertsEnabled: Boolean,
    val hasSystemPermission: Boolean,
    val fcmToken: String?
)

object NotificationHelper {
    private const val TAG = "NotificationHelper"
    private const val PREFS_NAME = "texpark_notification_prefs"
    private const val KEY_PUSH_ENABLED = "push_enabled"
    private const val KEY_STREAK_ALERTS = "streak_alerts"
    private const val KEY_AI_ALERTS = "ai_alerts"
    private const val KEY_PROMPTED_PERMISSION = "prompted_permission"
    private const val KEY_FCM_TOKEN = "fcm_token"

    const val CHANNEL_AI_UPDATES = "texpark_ai_updates"
    const val CHANNEL_DAILY_STREAK = "texpark_daily_streak"
    const val CHANNEL_STUDIO_ALERTS = "texpark_studio_alerts"

    const val TOPIC_ALL_UPDATES = "texpark_all"
    const val TOPIC_DAILY_STREAK = "texpark_streaks"

    private val notificationIdCounter = AtomicInteger(1001)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun shouldPromptRuntimePermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (hasNotificationPermission(context)) return false
        return !prefs(context).getBoolean(KEY_PROMPTED_PERMISSION, false)
    }

    fun markRuntimePermissionPrompted(context: Context) {
        prefs(context).edit().putBoolean(KEY_PROMPTED_PERMISSION, true).apply()
    }

    fun readSnapshot(context: Context): NotificationSettingsSnapshot {
        val p = prefs(context)
        return NotificationSettingsSnapshot(
            pushEnabled = p.getBoolean(KEY_PUSH_ENABLED, true),
            streakAlertsEnabled = p.getBoolean(KEY_STREAK_ALERTS, true),
            aiAlertsEnabled = p.getBoolean(KEY_AI_ALERTS, true),
            hasSystemPermission = hasNotificationPermission(context),
            fcmToken = p.getString(KEY_FCM_TOKEN, null)
        )
    }

    fun setPushEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PUSH_ENABLED, enabled).apply()
        syncFcmSubscriptions(context)
    }

    fun setStreakAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_STREAK_ALERTS, enabled).apply()
        syncFcmSubscriptions(context)
    }

    fun setAiAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AI_ALERTS, enabled).apply()
        syncFcmSubscriptions(context)
    }

    fun saveFcmToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val aiChannel = NotificationChannel(
            CHANNEL_AI_UPDATES,
            "Texpark AI Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for Texpark AI replies and feature updates"
        }

        val streakChannel = NotificationChannel(
            CHANNEL_DAILY_STREAK,
            "Daily Streak & Rebels",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for daily login streaks and Rebels credits"
        }

        val studioChannel = NotificationChannel(
            CHANNEL_STUDIO_ALERTS,
            "Studio Announcements",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "General studio news and creator tools notifications"
        }

        manager.createNotificationChannels(listOf(aiChannel, streakChannel, studioChannel))
    }

    fun syncFcmSubscriptions(context: Context) {
        ensureChannels(context)
        try {
            val messaging = Firebase.messaging
            messaging.token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    saveFcmToken(context, token)
                    Log.d(TAG, "FCM token synced")
                }
            }.addOnFailureListener { err ->
                Log.w(TAG, "Could not fetch FCM token", err)
            }

            val snapshot = readSnapshot(context)
            if (snapshot.pushEnabled && snapshot.aiAlertsEnabled) {
                messaging.subscribeToTopic(TOPIC_ALL_UPDATES)
            } else {
                messaging.unsubscribeFromTopic(TOPIC_ALL_UPDATES)
            }

            if (snapshot.pushEnabled && snapshot.streakAlertsEnabled) {
                messaging.subscribeToTopic(TOPIC_DAILY_STREAK)
            } else {
                messaging.unsubscribeFromTopic(TOPIC_DAILY_STREAK)
            }
        } catch (e: Exception) {
            Log.w(TAG, "FCM topic sync skipped", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(
        context: Context,
        channelId: String = CHANNEL_AI_UPDATES,
        title: String,
        body: String,
        notificationId: Int = notificationIdCounter.getAndIncrement()
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted")
            return false
        }

        val snapshot = readSnapshot(context)
        if (!snapshot.pushEnabled) return false
        if (channelId == CHANNEL_DAILY_STREAK && !snapshot.streakAlertsEnabled) return false
        if (channelId == CHANNEL_AI_UPDATES && !snapshot.aiAlertsEnabled) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_AI_UPDATES) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied while posting", e)
            false
        }
    }
}
