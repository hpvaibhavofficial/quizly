package com.example.quizz_appp.dto;

/**
 * One row in a topic (category + quiz length) leaderboard — best raw score in that bucket.
 */
public class TopicLeaderboardEntryDTO {

    private int rank;
    private String displayName;
    private String publicUserId;
    private int bestScore;
    /** True when this row is the current authenticated user. */
    private boolean you;

    public TopicLeaderboardEntryDTO() {}

    public TopicLeaderboardEntryDTO(int rank, String displayName, String publicUserId, int bestScore) {
        this(rank, displayName, publicUserId, bestScore, false);
    }

    public TopicLeaderboardEntryDTO(int rank, String displayName, String publicUserId, int bestScore, boolean you) {
        this.rank = rank;
        this.displayName = displayName;
        this.publicUserId = publicUserId;
        this.bestScore = bestScore;
        this.you = you;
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

    public int getBestScore() {
        return bestScore;
    }

    public void setBestScore(int bestScore) {
        this.bestScore = bestScore;
    }

    public boolean isYou() {
        return you;
    }

    public void setYou(boolean you) {
        this.you = you;
    }
}
