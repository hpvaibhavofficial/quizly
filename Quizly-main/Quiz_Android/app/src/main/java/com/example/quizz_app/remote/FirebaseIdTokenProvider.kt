package com.example.quizz_app.remote

import com.example.quizz_app.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Fetches Firebase ID tokens for REST (OkHttp) and WebSocket handshake.
 * Does not fall back to cached SharedPreferences when there is no [FirebaseUser] — that avoids
 * sending stale tokens after sign-out or process death.
 */
object FirebaseIdTokenProvider {

    suspend fun suspendGetFreshToken(sessionManager: SessionManager): String? {
        val user = FirebaseAuth.getInstance().currentUser ?: return null
        // Prefer cached valid token first (fast path for cold start + every API call).
        var token = awaitIdToken(user, forceRefresh = false)
        if (token.isNullOrBlank()) {
            token = awaitIdToken(user, forceRefresh = true)
        }
        if (!token.isNullOrBlank()) {
            sessionManager.saveFirebaseToken(token)
        }
        return token?.takeIf { it.isNotBlank() }
    }

    /** For [okhttp3.Interceptor] (background thread). */
    fun blockingGetFreshToken(sessionManager: SessionManager): String? =
        runBlocking { suspendGetFreshToken(sessionManager) }

    private suspend fun awaitIdToken(user: FirebaseUser, forceRefresh: Boolean): String? =
        suspendCancellableCoroutine { cont ->
            user.getIdToken(forceRefresh).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    cont.resume(task.result?.token)
                } else {
                    cont.resume(null)
                }
            }
        }
}
