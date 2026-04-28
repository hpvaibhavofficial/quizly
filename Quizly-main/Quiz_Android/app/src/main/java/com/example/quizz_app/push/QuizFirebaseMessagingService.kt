/**
 * Firebase Cloud Messaging (FCM): push from Firebase Console (Engage → Messaging) or your backend
 * (Firebase Admin SDK). In-app banners use Firebase In-App Messaging (Engage → In-App Messaging),
 * delivered by firebase-inappmessaging-display-ktx — not this class.
 */
package com.example.quizz_app.push

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.quizz_app.MainActivity2
import com.example.quizz_app.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives FCM data + notification payloads. Shows a system notification when the app is in foreground
 * or when the payload is data-only (notification block may be null).
 */
class QuizFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        FcmRegistrar.syncTokenToServer(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        val channelId = getString(R.string.default_notification_channel_id)
        val intent = Intent(this, MainActivity2::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_INBOX, true)
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_quizly_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(message.messageId?.hashCode() ?: title.hashCode(), notification)
    }

    companion object {
        const val EXTRA_OPEN_INBOX = "extra_open_inbox"
    }
}
