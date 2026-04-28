package com.example.quizz_app.remote

import com.google.gson.annotations.SerializedName

data class MeResponse(
    @SerializedName("email")
    val email: String = "",
    @SerializedName("firebaseUid")
    val firebaseUid: String = "",
    @SerializedName("displayName")
    val displayName: String? = null,
    @SerializedName("onboardingComplete")
    val onboardingComplete: Boolean? = null,
    /**
     * Server: true only when `onboarding_complete` is explicitly false in DB.
     * Prefer this over [onboardingComplete] for routing — missing field = not forced onboarding.
     */
    @SerializedName("needsOnboarding")
    val needsOnboarding: Boolean? = null,
    @SerializedName("preferredLanguageTag")
    val preferredLanguageTag: String? = null
) {
    /** True when server explicitly requires name/language flow. */
    fun requiresServerOnboarding(): Boolean = needsOnboarding == true

    @Deprecated("Use requiresServerOnboarding() + displayName checks")
    fun isOnboardingDone(): Boolean = onboardingComplete != false
}
