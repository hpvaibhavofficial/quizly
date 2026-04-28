package com.example.quizz_app.push

import android.content.Context
import com.example.quizz_app.remote.FcmTokenRequest
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.utils.SessionManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object FcmRegistrar {

    fun registerIfLoggedIn(context: Context) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) return@addOnCompleteListener
            val token = task.result ?: return@addOnCompleteListener
            syncTokenToServer(context.applicationContext, token)
        }
    }

    fun syncTokenToServer(context: Context, token: String) {
        val session = SessionManager(context)
        if (!session.isLoggedIn()) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                RetrofitClient.create(context).registerFcmToken(FcmTokenRequest(token))
            }
        }
    }
}
