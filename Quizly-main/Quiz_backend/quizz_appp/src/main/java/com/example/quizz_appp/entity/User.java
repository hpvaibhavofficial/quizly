package com.example.quizz_appp.entity;

import jakarta.persistence.*;

import java.security.Principal;
import java.time.LocalDate;

@Entity
@Table(name = "users")
public class User implements Principal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 🔐 Firebase identity bridge
    @Column(nullable = false, unique = true)
    private String firebaseUid;

    // Email from Firebase token
    @Column(nullable = false, unique = true)
    private String email;

    // Display name (from Firebase or user-set)
    private String displayName;

    /**
     * {@code false} = user must finish in-app onboarding (name + language).
     * {@code null} = legacy row (treated as onboarding done).
     */
    @Column(name = "onboarding_complete")
    private Boolean onboardingComplete;

    @Column(name = "preferred_language_tag", length = 16)
    private String preferredLanguageTag;

    /** Unique public ID for display (e.g. leaderboard). Set once at creation, immutable. */
    @Column(unique = true)
    private String publicUserId;

    @Column(nullable = false)
    private boolean active;

    private long points;

    /** Primary progression currency: normalized XP (solo/custom/1v1). Exposed as "points" in leaderboard API. */
    @Column(nullable = false)
    private long totalNormalizedXp = 0L;

    /** Solo + custom quiz submissions (not 1v1). */
    @Column(nullable = false)
    private int quizAttemptsCount = 0;

    /** Completed 1v1 matches (for stats). */
    @Column(nullable = false)
    private int multiplayerMatchesPlayed = 0;

    @Column(nullable = false)
    private long totalCorrectAnswers = 0L;

    @Column(nullable = false)
    private long totalQuestionsAnswered = 0L;

    @Column(nullable = false)
    private int currentStreakDays = 0;

    @Column(nullable = false)
    private int bestStreakDays = 0;

    private LocalDate lastQuizActivityDate;

    // Multiplayer stats
    private int totalWins = 0;
    private int totalLosses = 0;
    private int totalGamesPlayed = 0;

    /** Latest FCM registration token for push notifications (device may rotate). */
    @Column(name = "fcm_registration_token", length = 512)
    private String fcmRegistrationToken;

    // 🔹 JPA needs this
    public User() {}

    // 🔹 Convenience constructor
    public User(String firebaseUid, String email) {
        this.firebaseUid = firebaseUid;
        this.email = email;
        this.active = true;
        this.points = 0;
        this.totalNormalizedXp = 0L;
        this.totalWins = 0;
        this.totalLosses = 0;
        this.totalGamesPlayed = 0;
    }

    // 🔹 Getters & Setters

    public Long getId() {
        return id;
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getPoints() {
        return points;
    }

    public void setPoints(long points) {
        this.points = points;
    }

    public long getTotalNormalizedXp() {
        return totalNormalizedXp;
    }

    public void setTotalNormalizedXp(long totalNormalizedXp) {
        this.totalNormalizedXp = totalNormalizedXp;
    }

    public int getQuizAttemptsCount() {
        return quizAttemptsCount;
    }

    public void setQuizAttemptsCount(int quizAttemptsCount) {
        this.quizAttemptsCount = quizAttemptsCount;
    }

    public int getMultiplayerMatchesPlayed() {
        return multiplayerMatchesPlayed;
    }

    public void setMultiplayerMatchesPlayed(int multiplayerMatchesPlayed) {
        this.multiplayerMatchesPlayed = multiplayerMatchesPlayed;
    }

    public long getTotalCorrectAnswers() {
        return totalCorrectAnswers;
    }

    public void setTotalCorrectAnswers(long totalCorrectAnswers) {
        this.totalCorrectAnswers = totalCorrectAnswers;
    }

    public long getTotalQuestionsAnswered() {
        return totalQuestionsAnswered;
    }

    public void setTotalQuestionsAnswered(long totalQuestionsAnswered) {
        this.totalQuestionsAnswered = totalQuestionsAnswered;
    }

    public int getCurrentStreakDays() {
        return currentStreakDays;
    }

    public void setCurrentStreakDays(int currentStreakDays) {
        this.currentStreakDays = currentStreakDays;
    }

    public int getBestStreakDays() {
        return bestStreakDays;
    }

    public void setBestStreakDays(int bestStreakDays) {
        this.bestStreakDays = bestStreakDays;
    }

    public LocalDate getLastQuizActivityDate() {
        return lastQuizActivityDate;
    }

    public void setLastQuizActivityDate(LocalDate lastQuizActivityDate) {
        this.lastQuizActivityDate = lastQuizActivityDate;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Boolean getOnboardingComplete() {
        return onboardingComplete;
    }

    public void setOnboardingComplete(Boolean onboardingComplete) {
        this.onboardingComplete = onboardingComplete;
    }

    public String getPreferredLanguageTag() {
        return preferredLanguageTag;
    }

    public void setPreferredLanguageTag(String preferredLanguageTag) {
        this.preferredLanguageTag = preferredLanguageTag;
    }

    public String getPublicUserId() {
        return publicUserId;
    }

    public void setPublicUserId(String publicUserId) {
        this.publicUserId = publicUserId;
    }

    public int getTotalWins() {
        return totalWins;
    }

    public void setTotalWins(int totalWins) {
        this.totalWins = totalWins;
    }

    public int getTotalLosses() {
        return totalLosses;
    }

    public void setTotalLosses(int totalLosses) {
        this.totalLosses = totalLosses;
    }

    public int getTotalGamesPlayed() {
        return totalGamesPlayed;
    }

    public void setTotalGamesPlayed(int totalGamesPlayed) {
        this.totalGamesPlayed = totalGamesPlayed;
    }

    public String getFcmRegistrationToken() {
        return fcmRegistrationToken;
    }

    public void setFcmRegistrationToken(String fcmRegistrationToken) {
        this.fcmRegistrationToken = fcmRegistrationToken;
    }

    public void incrementWins() {
        this.totalWins++;
        this.totalGamesPlayed++;
    }

    public void incrementLosses() {
        this.totalLosses++;
        this.totalGamesPlayed++;
    }

    /** Principal name for WebSocket and security (Firebase UID). */
    @Override
    public String getName() {
        return firebaseUid;
    }
}
