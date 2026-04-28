package com.example.quizz_app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.example.quizz_app.utils.AppLocaleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Firebase Engage setup (same [google-services.json] project):
 * - **FCM** — [com.example.quizz_app.push.QuizFirebaseMessagingService] + [com.example.quizz_app.push.FcmRegistrar].
 * - **In-App Messaging** — `firebase-inappmessaging-display-ktx`; campaigns only in Firebase Console.
 * - **Analytics** — `firebase-analytics-ktx` (helps In-App audience targeting).
 */
class QuizApplication : Application() {

    /**
     * Long-running work that must survive individual activities (e.g. splash-time home prefetch).
     * Child jobs are cancelled on process death only.
     */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        AppLocaleHelper.applyStoredLocale(this)
        Log.i(TAG, "API base URL: ${BuildConfig.BASE_URL}")
        Log.i(TAG, "WebSocket URL: ${BuildConfig.WS_URL}")
        Log.i(TAG, "Build: ${BuildConfig.BUILD_TYPE}, version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val id = getString(R.string.default_notification_channel_id)
        val channel = NotificationChannel(
            id,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "QuizlyConfig"
    }
}
