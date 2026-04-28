package com.example.quizz_app.dto

import com.google.gson.annotations.SerializedName

// --- POST /qizzsection/score (optional server-side exam marking) ---

data class QuestionAttemptDto(
    @SerializedName("correctAnswer") val correctAnswer: Int,
    val selectedAnswer: Int? = null,
    val correctAnswers: List<Int>? = null,
    val selectedAnswers: List<Int>? = null,
    val marks: Double = 1.0,
    val negativeMarks: Double = 0.0
)

data class QuizScoreRequest(
    val examMode: Boolean = false,
    val negativeMarkingRequested: Boolean = false,
    val attempts: List<QuestionAttemptDto>
)

data class QuizScoreResponse(
    @SerializedName("totalQuestions") val totalQuestions: Int = 0,
    @SerializedName("correctCount") val correctCount: Int = 0,
    @SerializedName("wrongCount") val wrongCount: Int = 0,
    @SerializedName("unansweredCount") val unansweredCount: Int = 0,
    @SerializedName("totalMarks") val totalMarks: Double = 0.0,
    @SerializedName("negativeMarkingApplied") val negativeMarkingApplied: Boolean = false
)

// --- POST /quizzsection/submit (persist attempt + points; requires auth) ---

data class QuestionAnswerDto(
    val selectedOption: Int = -1,
    val selectedOptions: List<Int>? = null,
    val correctOption: Int = 0,
    val correctOptions: List<Int>? = null
)

data class QuizSubmitRequest(
    val category: String,
    val questions: List<QuestionAnswerDto>,
    val timerSecondsPerQuestion: Int? = null,
    val quizMode: String? = null
)

data class TopicLeaderboardEntryDto(
    @SerializedName("rank") val rank: Int = 0,
    @SerializedName("displayName") val displayName: String = "",
    @SerializedName("publicUserId") val publicUserId: String? = null,
    @SerializedName("bestScore") val bestScore: Int = 0,
    /** Server marks the row for the signed-in user (best score in this topic bucket). */
    @SerializedName("you") val you: Boolean = false
)

data class TopicStatsDto(
    @SerializedName("userRank") val userRank: Int = 0,
    @SerializedName("totalParticipants") val totalParticipants: Int = 0,
    @SerializedName("averageScoreAcrossAttempts") val averageScoreAcrossAttempts: Double = 0.0,
    @SerializedName("bestScoreInTopic") val bestScoreInTopic: Int = 0,
    @SerializedName("percentilePlayersBelowYou") val percentilePlayersBelowYou: Double = 0.0,
    @SerializedName("topEntries") val topEntries: List<TopicLeaderboardEntryDto> = emptyList()
)

data class QuizSubmitResponse(
    @SerializedName("score") val score: Int = 0,
    @SerializedName("totalQuestions") val totalQuestions: Int = 0,
    @SerializedName("correctCount") val correctCount: Int = 0,
    @SerializedName("accuracyPercent") val accuracyPercent: Double = 0.0,
    @SerializedName("normalizedXpEarned") val normalizedXpEarned: Long = 0L,
    @SerializedName("totalNormalizedXpAfter") val totalNormalizedXpAfter: Long = 0L,
    @SerializedName("levelAfter") val levelAfter: Int = 1,
    @SerializedName("accountPointsAfter") val accountPointsAfter: Long = 0L,
    @SerializedName("topicStats") val topicStats: TopicStatsDto? = null
)
