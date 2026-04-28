package com.example.quizz_app.ui.result

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.quizz_app.dto.Question
import com.example.quizz_app.dto.QuestionAnswerDto
import com.example.quizz_app.dto.QuizScoreResponse
import com.example.quizz_app.dto.QuizSubmitResponse
import com.example.quizz_app.dto.TopicStatsDto
import com.example.quizz_app.utils.PendingQuizSubmit

/**
 * Shared state for tabbed result screen (Analysis / Solutions / topic Leaderboard).
 */
class ResultFlowViewModel : ViewModel() {

    var score: Int = 0
        private set
    var total: Int = 0
        private set
    var wrongCount: Int = 0
        private set
    var unansweredCount: Int = 0
        private set
    var examMode: Boolean = false
        private set
    var negativeMarkingRequested: Boolean = false
        private set
    var category: String = ""
        private set
    var questions: List<Question> = emptyList()
        private set
    var answers: List<QuestionAnswerDto> = emptyList()
        private set

    /** SOLO static quizzes show local topic leaderboard tab + topic stats. */
    var showTopicLeaderboard: Boolean = false
        private set

    var hadPendingSubmit: Boolean = false
        private set

    var signedIn: Boolean = false
        private set

    private val _submitResponse = MutableLiveData<QuizSubmitResponse?>()
    val submitResponse: LiveData<QuizSubmitResponse?> = _submitResponse

    /** Server-weighted exam marks (POST /qizzsection/score); null if not exam or request failed. */
    private val _examScoreResponse = MutableLiveData<QuizScoreResponse?>()
    val examScoreResponse: LiveData<QuizScoreResponse?> = _examScoreResponse

    private val _topicStats = MutableLiveData<TopicStatsDto?>()
    val topicStats: LiveData<TopicStatsDto?> = _topicStats

    private val _syncFailed = MutableLiveData(false)
    val syncFailed: LiveData<Boolean> = _syncFailed

    private val _syncInProgress = MutableLiveData(false)
    val syncInProgress: LiveData<Boolean> = _syncInProgress

    fun initFrom(
        score: Int,
        total: Int,
        wrongCount: Int,
        unansweredCount: Int,
        examMode: Boolean,
        negativeMarkingRequested: Boolean,
        pending: PendingQuizSubmit?,
        signedIn: Boolean
    ) {
        this.score = score
        this.total = total
        this.wrongCount = wrongCount
        this.unansweredCount = unansweredCount
        this.examMode = examMode
        this.negativeMarkingRequested = negativeMarkingRequested
        this.signedIn = signedIn
        hadPendingSubmit = pending != null
        _topicStats.value = null
        _examScoreResponse.value = null
        if (pending != null) {
            category = pending.category
            questions = pending.questionsForExam
            answers = pending.answers
            showTopicLeaderboard = pending.quizMode.equals("SOLO", ignoreCase = true)
        } else {
            category = ""
            questions = emptyList()
            answers = emptyList()
            showTopicLeaderboard = false
        }
    }

    fun postSubmitResponse(response: QuizSubmitResponse?) {
        _submitResponse.value = response
        _topicStats.value = response?.topicStats
    }

    fun postExamScoreResponse(response: QuizScoreResponse?) {
        _examScoreResponse.value = response
    }

    fun postTopicStatsFromFetch(stats: TopicStatsDto?) {
        _topicStats.value = stats
    }

    fun postSyncFailed(failed: Boolean) {
        _syncFailed.value = failed
    }

    fun postSyncInProgress(inProgress: Boolean) {
        _syncInProgress.value = inProgress
    }
}
