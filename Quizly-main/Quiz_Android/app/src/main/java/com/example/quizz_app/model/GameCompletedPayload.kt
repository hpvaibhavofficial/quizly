package com.example.quizz_app.model

data class GameCompletedPayload(
    val finalScores: Map<String, Double>,
    val winnerId: String?,
    val isDraw: Boolean,
    val opponentLeft: Boolean = false,
    val playerDisplayNames: Map<String, String>? = null,
    /** XP earned this match per player (userId → xp). Populated by server. */
    val xpEarned: Map<String, Long>? = null,
    /** Total questions in this game. */
    val totalQuestions: Int = 0,
    /** Accuracy percentage per player (userId → 0.0–100.0). */
    val accuracyPercent: Map<String, Double>? = null
)
