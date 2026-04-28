package com.example.quizz_app.model

data class NextQuestionPayload(
    val questionIndex: Int,
    val question: String,
    val options: List<String>,
    /** Per-question timer in seconds; same on both devices (synced). */
    val timerSeconds: Int = 30,
    /** Number of correct answers required. 1 = single-select, >1 = multi-select (checkboxes). */
    val correctAnswerCount: Int = 1,
    /** Optional PYQ / source chip when server provides verified metadata. */
    val sourceLabel: String? = null,
    val sourceYear: Int? = null
)
