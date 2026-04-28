package com.example.quizz_appp.dto;

/**
 * Result of POST /quizzsection/submit — one quiz attempt with normalized XP breakdown.
 */
public class QuizSubmitResponse {

    private int score;
    private int totalQuestions;
    private int correctCount;
    private double accuracyPercent;
    /** Normalized XP granted for this attempt only. */
    private long normalizedXpEarned;
    /** Total normalized XP after this attempt (lifetime). */
    private long totalNormalizedXpAfter;
    private int levelAfter;
    /** Legacy points column (kept in sync with XP updates). */
    private long accountPointsAfter;

    /** Present for SOLO (static) quizzes: rank in topic bucket; null for CUSTOM. */
    private TopicStatsDTO topicStats;

    public QuizSubmitResponse() {}

    public QuizSubmitResponse(int score, int totalQuestions, int correctCount, double accuracyPercent,
                              long normalizedXpEarned, long totalNormalizedXpAfter, int levelAfter,
                              long accountPointsAfter) {
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.correctCount = correctCount;
        this.accuracyPercent = accuracyPercent;
        this.normalizedXpEarned = normalizedXpEarned;
        this.totalNormalizedXpAfter = totalNormalizedXpAfter;
        this.levelAfter = levelAfter;
        this.accountPointsAfter = accountPointsAfter;
    }

    public QuizSubmitResponse(int score, int totalQuestions, int correctCount, double accuracyPercent,
                              long normalizedXpEarned, long totalNormalizedXpAfter, int levelAfter,
                              long accountPointsAfter, TopicStatsDTO topicStats) {
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.correctCount = correctCount;
        this.accuracyPercent = accuracyPercent;
        this.normalizedXpEarned = normalizedXpEarned;
        this.totalNormalizedXpAfter = totalNormalizedXpAfter;
        this.levelAfter = levelAfter;
        this.accountPointsAfter = accountPointsAfter;
        this.topicStats = topicStats;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    public double getAccuracyPercent() {
        return accuracyPercent;
    }

    public void setAccuracyPercent(double accuracyPercent) {
        this.accuracyPercent = accuracyPercent;
    }

    public long getNormalizedXpEarned() {
        return normalizedXpEarned;
    }

    public void setNormalizedXpEarned(long normalizedXpEarned) {
        this.normalizedXpEarned = normalizedXpEarned;
    }

    public long getTotalNormalizedXpAfter() {
        return totalNormalizedXpAfter;
    }

    public void setTotalNormalizedXpAfter(long totalNormalizedXpAfter) {
        this.totalNormalizedXpAfter = totalNormalizedXpAfter;
    }

    public int getLevelAfter() {
        return levelAfter;
    }

    public void setLevelAfter(int levelAfter) {
        this.levelAfter = levelAfter;
    }

    public long getAccountPointsAfter() {
        return accountPointsAfter;
    }

    public void setAccountPointsAfter(long accountPointsAfter) {
        this.accountPointsAfter = accountPointsAfter;
    }

    public TopicStatsDTO getTopicStats() {
        return topicStats;
    }

    public void setTopicStats(TopicStatsDTO topicStats) {
        this.topicStats = topicStats;
    }
}
