package com.example.quizz_app.model

data class AnswerResultPayload(
    val userId: String,
    val questionIndex: Int,
    val selectedOption: Int,
    val correct: Boolean,
    /** Partial score awarded (0.0–1.0). 1.0 = full marks. Used for multi-select scoring. */
    val partialScore: Double = 0.0,
    /** All correct option indices (from server; same on every ANSWER_RESULT for that question). */
    val correctOptionIndices: List<Int>? = null,
    /** This player's selected indices; empty or null for timeout with no pick. Multi-select uses this list. */
    val selectedOptions: List<Int>? = null
)
