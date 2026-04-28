package com.example.quizz_app.utils

import android.content.Context

class SessionManager(context: Context) {
    private val prefs =
        context.getSharedPreferences("auth_session", Context.MODE_PRIVATE)

    fun setLoggedIn(loggedIn: Boolean) {
        prefs.edit().putBoolean("LOGGED_IN", loggedIn).apply()
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean("LOGGED_IN", false)
    }

    fun saveUserId(uid: String) {
        prefs.edit().putString("USER_ID", uid).apply()
    }

    fun getUserId(): String? {
        return prefs.getString("USER_ID", null)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun saveFirebaseToken(token: String) {
        prefs.edit().putString("FIREBASE_TOKEN", token).apply()
    }

    fun getFirebaseToken(): String? {
        return prefs.getString("FIREBASE_TOKEN", null)
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean("DARK_MODE", enabled).apply()
    }

    fun isDarkMode(): Boolean {
        return prefs.getBoolean("DARK_MODE", false)
    }

    /**
     * Three-way theme preference: "light", "dark", or "system".
     * Migrates automatically from the legacy DARK_MODE boolean if the new key
     * has never been written (dark → "dark", light → "system").
     */
    fun setThemeMode(mode: String) {
        prefs.edit().putString("THEME_MODE", mode).apply()
    }

    fun getThemeMode(): String {
        val stored = prefs.getString("THEME_MODE", null)
        if (stored != null) return stored
        // Migrate: if the user had explicitly turned on dark mode keep it;
        // everyone else gets "system" (better default than forced light).
        return if (prefs.contains("DARK_MODE") && prefs.getBoolean("DARK_MODE", false)) "dark" else "system"
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("ONBOARDING_COMPLETED", completed).apply()
    }

    fun isOnboardingCompleted(): Boolean {
        return prefs.getBoolean("ONBOARDING_COMPLETED", false)
    }

    /** BCP-47 language tag: en, hi, mr, bn, kn, ta */
    fun setAppLanguage(languageTag: String) {
        prefs.edit().putString("APP_LANGUAGE", languageTag).apply()
    }

    fun getAppLanguage(): String {
        return prefs.getString("APP_LANGUAGE", "en") ?: "en"
    }

    /** Set after display name exists on server or user completes profile setup. */
    fun setProfileSetupComplete(complete: Boolean) {
        prefs.edit().putBoolean("PROFILE_SETUP_COMPLETE", complete).apply()
    }

    fun isProfileSetupComplete(): Boolean {
        return prefs.getBoolean("PROFILE_SETUP_COMPLETE", false)
    }

    /**
     * After Google sign-in, if `/me` fails we still show profile; persisting this keeps the
     * "then pick language" step across process death. Cleared when profile step finishes.
     */
    fun setProfileSetupForceLanguageAfter(value: Boolean) {
        prefs.edit().putBoolean("PROFILE_SETUP_FORCE_LANG_AFTER", value).apply()
    }

    fun getProfileSetupForceLanguageAfter(): Boolean {
        return prefs.getBoolean("PROFILE_SETUP_FORCE_LANG_AFTER", false)
    }

    fun clearProfileSetupForceLanguageAfter() {
        prefs.edit().remove("PROFILE_SETUP_FORCE_LANG_AFTER").apply()
    }
}