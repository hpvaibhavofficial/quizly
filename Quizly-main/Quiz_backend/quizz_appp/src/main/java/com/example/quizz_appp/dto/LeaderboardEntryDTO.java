package com.example.quizz_appp.dto;

public class LeaderboardEntryDTO {
    private int rank;
    private String displayName;
    private String publicUserId;
    /** 1v1 wins (multiplayer). */
    private int wins;
    /** Total normalized XP (solo + custom + 1v1); same scale as app "points". */
    private long points;
    /** Overall accuracy across all counted attempts, 0–100. */
    private double accuracyPercent;
    private int quizAttemptsCount;
    private int multiplayerMatchesPlayed;
    /** Level from total XP (matches Android LevelCurve). */
    private int level;
    /** All questions answered (solo/custom + 1v1) for lifetime accuracy. */
    private long totalQuestionsAnswered;
    /** Legacy points column (synced with XP updates). */
    private long accountPoints;
    /** XP into current level (for progress bar). */
    private long xpIntoCurrentLevel;
    /** XP needed to complete the current level span (denominator for bar). */
    private long xpRequiredInCurrentLevel;
    /** Current daily streak (days). */
    private int streakDays;

    public LeaderboardEntryDTO() {}

    public LeaderboardEntryDTO(int rank, String displayName, String publicUserId, int wins, long points,
                               double accuracyPercent, int quizAttemptsCount, int multiplayerMatchesPlayed, int level,
                               long totalQuestionsAnswered, long accountPoints,
                               long xpIntoCurrentLevel, long xpRequiredInCurrentLevel,
                               int streakDays) {
        this.rank = rank;
        this.displayName = displayName;
        this.publicUserId = publicUserId;
        this.wins = wins;
        this.points = points;
        this.accuracyPercent = accuracyPercent;
        this.quizAttemptsCount = quizAttemptsCount;
        this.multiplayerMatchesPlayed = multiplayerMatchesPlayed;
        this.level = level;
        this.totalQuestionsAnswered = totalQuestionsAnswered;
        this.accountPoints = accountPoints;
        this.xpIntoCurrentLevel = xpIntoCurrentLevel;
        this.xpRequiredInCurrentLevel = xpRequiredInCurrentLevel;
        this.streakDays = streakDays;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getPublicUserId() {
        return publicUserId;
    }

    public void setPublicUserId(String publicUserId) {
        this.publicUserId = publicUserId;
    }

    public int getWins() {
        return wins;
    }

    public void setWins(int wins) {
        this.wins = wins;
    }

    public long getPoints() {
        return points;
    }

    public void setPoints(long points) {
        this.points = points;
    }

    public double getAccuracyPercent() {
        return accuracyPercent;
    }

    public void setAccuracyPercent(double accuracyPercent) {
        this.accuracyPercent = accuracyPercent;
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

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public long getTotalQuestionsAnswered() {
        return totalQuestionsAnswered;
    }

    public void setTotalQuestionsAnswered(long totalQuestionsAnswered) {
        this.totalQuestionsAnswered = totalQuestionsAnswered;
    }

    public long getAccountPoints() {
        return accountPoints;
    }

    public void setAccountPoints(long accountPoints) {
        this.accountPoints = accountPoints;
    }

    public long getXpIntoCurrentLevel() {
        return xpIntoCurrentLevel;
    }

    public void setXpIntoCurrentLevel(long xpIntoCurrentLevel) {
        this.xpIntoCurrentLevel = xpIntoCurrentLevel;
    }

    public long getXpRequiredInCurrentLevel() {
        return xpRequiredInCurrentLevel;
    }

    public void setXpRequiredInCurrentLevel(long xpRequiredInCurrentLevel) {
        this.xpRequiredInCurrentLevel = xpRequiredInCurrentLevel;
    }

    public int getStreakDays() {
        return streakDays;
    }

    public void setStreakDays(int streakDays) {
        this.streakDays = streakDays;
    }
}
