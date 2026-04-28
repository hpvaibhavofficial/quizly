package com.example.quizz_appp.dto;

import com.example.quizz_appp.entity.User;

/**
 * Profile + onboarding state for GET/PATCH /me and PATCH /me/onboarding.
 */
public class MeResponseDto {

    private String email;
    private String firebaseUid;
    private String displayName;
    /** Effective value: {@code null} in DB means legacy user (treated as complete). */
    private boolean onboardingComplete;
    /**
     * Explicit app onboarding (name + language). Only {@code true} when DB column is {@code Boolean.FALSE}.
     * Legacy rows with {@code null} onboarding_complete are {@code false} here so the app does not rely on
     * parsing {@link #onboardingComplete} alone (clients may treat missing JSON as "done").
     */
    private boolean needsOnboarding;
    private String preferredLanguageTag;

    public static MeResponseDto fromUser(User user) {
        MeResponseDto d = new MeResponseDto();
        d.email = user.getEmail();
        d.firebaseUid = user.getFirebaseUid();
        d.displayName = user.getDisplayName() != null ? user.getDisplayName() : "";
        Boolean oc = user.getOnboardingComplete();
        d.onboardingComplete = oc == null || oc;
        d.needsOnboarding = Boolean.FALSE.equals(oc);
        d.preferredLanguageTag = user.getPreferredLanguageTag();
        return d;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isOnboardingComplete() {
        return onboardingComplete;
    }

    public void setOnboardingComplete(boolean onboardingComplete) {
        this.onboardingComplete = onboardingComplete;
    }

    public boolean isNeedsOnboarding() {
        return needsOnboarding;
    }

    public void setNeedsOnboarding(boolean needsOnboarding) {
        this.needsOnboarding = needsOnboarding;
    }

    public String getPreferredLanguageTag() {
        return preferredLanguageTag;
    }

    public void setPreferredLanguageTag(String preferredLanguageTag) {
        this.preferredLanguageTag = preferredLanguageTag;
    }
}
