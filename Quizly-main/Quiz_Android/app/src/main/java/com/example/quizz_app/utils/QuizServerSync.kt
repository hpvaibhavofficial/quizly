package com.example.quizz_app.utils

import android.content.Context
import android.util.Log
import com.example.quizz_app.dto.Question
import com.example.quizz_app.dto.QuestionAnswerDto
import com.example.quizz_app.dto.QuestionAttemptDto
import com.example.quizz_app.dto.QuizScoreRequest
import com.example.quizz_app.dto.QuizScoreResponse
import com.example.quizz_app.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Server-side exam scoring (POST /qizzsection/score).
 * Quiz persistence + XP is handled in [com.example.quizz_app.ui.result.ResultFragment] via submit.
 */
object QuizServerSync {

    private const val TAG = "QuizServerSync"

    /**
     * Weighted marks + optional negative marking. Call from a coroutine; result is posted to the result UI.
     */
    suspend fun fetchExamScore(
        appContext: Context,
        questions: List<Question>,
        answers: List<QuestionAnswerDto>,
        examMode: Boolean,
        negativeMarkingRequested: Boolean
    ): QuizScoreResponse? {
        if (!examMode) return null
        return withContext(Dispatchers.IO) {
            try {
                val api = RetrofitClient.create(appContext)
                val attempts = buildAttempts(questions, answers)
                api.scoreQuiz(
                    QuizScoreRequest(
                        examMode = true,
                        negativeMarkingRequested = negativeMarkingRequested,
                        attempts = attempts
                    )
                )
            } catch (e: Exception) {
                Log.w(TAG, "scoreQuiz failed", e)
                null
            }
        }
    }

    private fun buildAttempts(
        questions: List<Question>,
        answers: List<QuestionAnswerDto>
    ): List<QuestionAttemptDto> =
        questions.mapIndexed { index, q ->
            val a = answers.getOrNull(index)
            val multi = q.isMultiSelect()
            if (multi) {
                QuestionAttemptDto(
                    correctAnswer = q.correct,
                    selectedAnswer = null,
                    correctAnswers = q.correctAnswers?.sorted(),
                    selectedAnswers = a?.selectedOptions?.sorted(),
                    marks = q.marks,
                    negativeMarks = q.negativeMarks
                )
            } else {
                QuestionAttemptDto(
                    correctAnswer = q.correct,
                    selectedAnswer = a?.selectedOption?.takeIf { it >= 0 },
                    correctAnswers = null,
                    selectedAnswers = null,
                    marks = q.marks,
                    negativeMarks = q.negativeMarks
                )
            }
        }
}
