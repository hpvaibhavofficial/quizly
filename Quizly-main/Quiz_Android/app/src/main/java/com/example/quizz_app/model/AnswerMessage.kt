package com.example.quizz_app.model

data class AnswerMessage(
    val roomId: Long,
    val roomCode: String,
    val userId: String,
    val questionIndex: Int,
    /** Single-select answer index. -1 = timeout. Use selectedOptions for multi-select. */
    val selectedOption: Int,
    /** Multi-select answer indices (non-null for multi-select questions). */
    val selectedOptions: List<Int>? = null
)
