package com.example.quizz_appp.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-topic stats for static (SOLO) quizzes: rank among players who attempted the same category
 * and question count, plus aggregate averages for the Analysis tab.
 */
public class TopicStatsDTO {

    /** 1-based rank by best score in bucket (tie-break: lower internal user id first). */
    private int userRank;
    private int totalParticipants;
    /** Mean raw score across all attempts in the bucket (not per-user best). */
    private double averageScoreAcrossAttempts;
    /** Highest raw score seen in any attempt in the bucket. */
    private int bestScoreInTopic;
    /**
     * Fraction of participants whose best score is strictly below yours, times 100 (0–100).
     */
    private double percentilePlayersBelowYou;

    private List<TopicLeaderboardEntryDTO> topEntries = new ArrayList<>();

    public TopicStatsDTO() {}

    public int getUserRank() {
        return userRank;
    }

    public void setUserRank(int userRank) {
        this.userRank = userRank;
    }

    public int getTotalParticipants() {
        return totalParticipants;
    }

    public void setTotalParticipants(int totalParticipants) {
        this.totalParticipants = totalParticipants;
    }

    public double getAverageScoreAcrossAttempts() {
        return averageScoreAcrossAttempts;
    }

    public void setAverageScoreAcrossAttempts(double averageScoreAcrossAttempts) {
        this.averageScoreAcrossAttempts = averageScoreAcrossAttempts;
    }

    public int getBestScoreInTopic() {
        return bestScoreInTopic;
    }

    public void setBestScoreInTopic(int bestScoreInTopic) {
        this.bestScoreInTopic = bestScoreInTopic;
    }

    public double getPercentilePlayersBelowYou() {
        return percentilePlayersBelowYou;
    }

    public void setPercentilePlayersBelowYou(double percentilePlayersBelowYou) {
        this.percentilePlayersBelowYou = percentilePlayersBelowYou;
    }

    public List<TopicLeaderboardEntryDTO> getTopEntries() {
        return topEntries;
    }

    public void setTopEntries(List<TopicLeaderboardEntryDTO> topEntries) {
        this.topEntries = topEntries != null ? topEntries : new ArrayList<>();
    }
}
