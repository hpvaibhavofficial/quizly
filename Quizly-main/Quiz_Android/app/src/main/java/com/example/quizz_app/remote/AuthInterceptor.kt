package com.example.quizz_app.remote

import android.util.Log
import com.example.quizz_app.utils.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = FirebaseIdTokenProvider.blockingGetFreshToken(sessionManager)
        if (token.isNullOrBlank()) {
            Log.w(TAG, "No Firebase ID token for ${chain.request().method} ${chain.request().url.encodedPath} — API will return 401")
        }

        val request = chain.request().newBuilder().apply {
            if (!token.isNullOrBlank()) {
                header("Authorization", "Bearer $token")
            }
        }.build()

        return chain.proceed(request)
    }

    companion object {
        private const val TAG = "AuthInterceptor"
    }
}