package com.example.quizz_app.model


sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    /**
     * Email/password flows use defaults. Google Sign-In sets [isGoogleSignIn] and [isNewGoogleUser]
     * (from Firebase [com.google.firebase.auth.AuthResult.getAdditionalUserInfo]).
     */
    data class Success(
        val isGoogleSignIn: Boolean = false,
        val isNewGoogleUser: Boolean = false
    ) : AuthState()

    data class Error(val message: String) : AuthState()
}
