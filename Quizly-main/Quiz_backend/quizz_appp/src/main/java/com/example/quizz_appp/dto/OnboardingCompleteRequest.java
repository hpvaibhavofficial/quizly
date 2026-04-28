package com.example.quizz_appp.dto;

/**
 * Completes app onboarding (language choice). Sets {@code onboarding_complete} true on the user.
 */
public class OnboardingCompleteRequest {

    private String languageTag;

    public String getLanguageTag() {
        return languageTag;
    }

    public void setLanguageTag(String languageTag) {
        this.languageTag = languageTag;
    }
}
