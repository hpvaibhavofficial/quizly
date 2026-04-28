package com.example.quizz_appp.dto.vs;

import java.util.Map;

public class GameCompletedPayload {

    private Map<String, Double> finalScores;
    private String winnerId;
    private boolean isDraw;
    /** True when game ended because the other player left */
    private boolean opponentLeft;
    /** Map of userId (as in finalScores) to display name for multiplayer UI */
    private Map<String, String> playerDisplayNames;
    /** XP earned this match per player (userId → xp). Mirrors normalizedXpService calculation. */
    private Map<String, Long> xpEarned;
    /** Total questions in this game (same for both players). */
    private int totalQuestions;
    /** Accuracy percentage per player (userId → 0.0–100.0). */
    private Map<String, Double> accuracyPercent;

    public GameCompletedPayload(Map<String, Double> finalScores, String winnerId, boolean isDraw) {
        this.finalScores = finalScores;
        this.winnerId = winnerId;
        this.isDraw = isDraw;
        this.opponentLeft = false;
    }

    public GameCompletedPayload(Map<String, Double> finalScores, String winnerId, boolean isDraw, boolean opponentLeft) {
        this.finalScores = finalScores;
        this.winnerId = winnerId;
        this.isDraw = isDraw;
        this.opponentLeft = opponentLeft;
    }

    public Map<String, String> getPlayerDisplayNames() {
        return playerDisplayNames;
    }

    public void setPlayerDisplayNames(Map<String, String> playerDisplayNames) {
        this.playerDisplayNames = playerDisplayNames;
    }

    public Map<String, Double> getFinalScores() {
        return finalScores;
    }

    public void setFinalScores(Map<String, Double> finalScores) {
        this.finalScores = finalScores;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public void setWinnerId(String winnerId) {
        this.winnerId = winnerId;
    }

    public boolean isDraw() {
        return isDraw;
    }

    public void setDraw(boolean draw) {
        isDraw = draw;
    }

    public boolean isOpponentLeft() {
        return opponentLeft;
    }

    public void setOpponentLeft(boolean opponentLeft) {
        this.opponentLeft = opponentLeft;
    }

    public Map<String, Long> getXpEarned() {
        return xpEarned;
    }

    public void setXpEarned(Map<String, Long> xpEarned) {
        this.xpEarned = xpEarned;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public Map<String, Double> getAccuracyPercent() {
        return accuracyPercent;
    }

    public void setAccuracyPercent(Map<String, Double> accuracyPercent) {
        this.accuracyPercent = accuracyPercent;
    }
}
