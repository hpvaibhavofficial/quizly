package com.example.quizz_app.utils

import com.example.quizz_app.dto.Question
import com.example.quizz_app.dto.QuestionAnswerDto

/**
 * Passes solo quiz payload from [com.example.quizz_app.ui.quiz.QuizFragment] to
 * [com.example.quizz_app.ui.result.ResultFragment] for a single POST /quizzsection/submit (no duplicate sync).
 */
data class PendingQuizSubmit(
    val category: String,
    val timerSeconds: Int,
    val quizMode: String,
    val examMode: Boolean,
    val negativeMarkingRequested: Boolean,
    val answers: List<QuestionAnswerDto>,
    val questionsForExam: List<Question>
)

object PendingQuizSubmitHolder {

    @Volatile
    private var pending: PendingQuizSubmit? = null

    fun set(payload: PendingQuizSubmit) {
        pending = payload
    }

    fun consume(): PendingQuizSubmit? {
        val p = pending
        pending = null
        return p
    }
}
