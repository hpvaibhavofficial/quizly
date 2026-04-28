package com.example.quizz_app.ui.multiplayer

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.quizz_app.dto.Question
import com.example.quizz_app.dto.QuestionAnswerDto
import com.example.quizz_app.model.*
import com.example.quizz_app.repository.MultiplayerRepository
import com.example.quizz_app.R
import com.example.quizz_app.utils.Constants
import com.example.quizz_app.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** ViewModel for managing multiplayer quiz state */
class MultiplayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MultiplayerRepository(application)

    // Room state
    private val _roomCode = MutableLiveData<String?>()
    val roomCode: LiveData<String?> = _roomCode

    private val _roomId = MutableLiveData<Long?>()
    val roomId: LiveData<Long?> = _roomId

    private val _roomStatus = MutableLiveData<RoomStatus?>()
    val roomStatus: LiveData<RoomStatus?> = _roomStatus

    // WebSocket connection
    private val _isConnected = MutableLiveData<Boolean>(false)
    val isConnected: LiveData<Boolean> = _isConnected

    // Game state
    private val _currentQuestion = MutableLiveData<NextQuestionPayload?>()
    val currentQuestion: LiveData<NextQuestionPayload?> = _currentQuestion

    private val _answerResults = MutableLiveData<AnswerResultPayload>()
    val answerResults: LiveData<AnswerResultPayload> = _answerResults

    private val _gameOver = MutableLiveData<GameCompletedPayload?>()
    val gameOver: LiveData<GameCompletedPayload?> = _gameOver

    // Scores tracking (Double to support partial marks from multi-select questions)
    private val _myScore = MutableLiveData<Double>(0.0)
    val myScore: LiveData<Double> = _myScore

    private val _opponentScore = MutableLiveData<Double>(0.0)
    val opponentScore: LiveData<Double> = _opponentScore

    // User ID (temporary for testing)
    private val _userId = MutableLiveData<String?>()
    val userId: LiveData<String?> = _userId

    // UI states
    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    /** Set after uploading PDF/Word for document-based room; pass to createRoom as documentUrl. */
    private val _uploadedDocumentId = MutableLiveData<String?>(null)
    val uploadedDocumentId: LiveData<String?> = _uploadedDocumentId

    /** True when this player created the room (host); false when they joined as a guest. */
    private val _isHost = MutableLiveData<Boolean>(false)
    val isHost: LiveData<Boolean> = _isHost

    /** Count of questions seen this game — used to calculate accuracy on the result screen. */
    private val _totalQuestionsInGame = MutableLiveData<Int>(0)
    val totalQuestionsInGame: LiveData<Int> = _totalQuestionsInGame

    /** Fires true when the server confirms the game is starting (questions being generated). */
    private val _gameStarting = MutableLiveData<Boolean>(false)
    val gameStarting: LiveData<Boolean> = _gameStarting

    // Waiting for opponent answer
    private val _waitingForOpponent = MutableLiveData<Boolean>(false)
    val waitingForOpponent: LiveData<Boolean> = _waitingForOpponent
    
    // Track if current user has answered
    private val _hasAnsweredCurrentQuestion = MutableLiveData<Boolean>(false)
    val hasAnsweredCurrentQuestion: LiveData<Boolean> = _hasAnsweredCurrentQuestion
    
    // Track opponent's answer status
    private val _opponentAnswered = MutableLiveData<Boolean>(false)
    val opponentAnswered: LiveData<Boolean> = _opponentAnswered
    
    // Track answer results for current question
    private val _myAnswerResult = MutableLiveData<AnswerResultPayload?>()
    val myAnswerResult: LiveData<AnswerResultPayload?> = _myAnswerResult
    
    private val _opponentAnswerResult = MutableLiveData<AnswerResultPayload?>()
    val opponentAnswerResult: LiveData<AnswerResultPayload?> = _opponentAnswerResult

    /** Stem + options per question index (for post-game solution review). */
    private val questionSnapshotsByIndex = linkedMapOf<Int, NextQuestionPayload>()
    private val multiplayerReviewQuestions = linkedMapOf<Int, Question>()
    private val multiplayerReviewAnswers = linkedMapOf<Int, QuestionAnswerDto>()

    init {
        setupWebSocketCallbacks()
    }

    private fun setupWebSocketCallbacks() {
        repository.onConnectionChanged = { connected ->
            _isConnected.postValue(connected)
            Log.d(TAG, "Connection status: $connected")
        }

        repository.onGameStarting = {
            Log.d(TAG, "GAME_STARTING received — showing loading UI")
            _gameStarting.postValue(true)
        }

        repository.onStartQuestion = { payload ->
            Log.d(TAG, "Start question: Q${payload.questionIndex}")
            Log.d(TAG, "Question text: ${payload.question}")
            Log.d(TAG, "Options count: ${payload.options.size}")
            Log.d(TAG, "Options: ${payload.options}")
            // Reset answer states for new question
            _hasAnsweredCurrentQuestion.postValue(false)
            _opponentAnswered.postValue(false)
            _myAnswerResult.postValue(null)
            _opponentAnswerResult.postValue(null)
            _waitingForOpponent.postValue(false)
            _totalQuestionsInGame.postValue((_totalQuestionsInGame.value ?: 0) + 1)
            questionSnapshotsByIndex[payload.questionIndex] = payload
            _currentQuestion.postValue(payload)
        }

        repository.onNextQuestion = { payload ->
            Log.d(TAG, "Next question: Q${payload.questionIndex}")
            Log.d(TAG, "Question text: ${payload.question}")
            Log.d(TAG, "Options count: ${payload.options.size}")
            Log.d(TAG, "Options: ${payload.options}")
            // Reset answer states for new question
            _hasAnsweredCurrentQuestion.postValue(false)
            _opponentAnswered.postValue(false)
            _myAnswerResult.postValue(null)
            _opponentAnswerResult.postValue(null)
            _waitingForOpponent.postValue(false)
            _totalQuestionsInGame.postValue((_totalQuestionsInGame.value ?: 0) + 1)
            questionSnapshotsByIndex[payload.questionIndex] = payload
            _currentQuestion.postValue(payload)
        }

        repository.onAnswerResult = { payload ->
            Log.d(TAG, "Answer result: User=${payload.userId}, Question=${payload.questionIndex}, Option=${payload.selectedOption}, Correct=${payload.correct}")
            _answerResults.postValue(payload)

            // Track who answered
            if (payload.userId == _userId.value) {
                // My answer
                _myAnswerResult.postValue(payload)
                recordMultiplayerReview(payload)
                _hasAnsweredCurrentQuestion.postValue(true)
                // Check if opponent has also answered
                if (_opponentAnswered.value == true) {
                    // Both answered, waiting for NEXT_QUESTION
                    _waitingForOpponent.postValue(false)
                } else {
                    // Waiting for opponent
                    _waitingForOpponent.postValue(true)
                }
                
                // Update score using partialScore (1.0 = full, 0.5 = partial, 0.0 = wrong)
                if (payload.partialScore > 0.0) {
                    _myScore.postValue((_myScore.value ?: 0.0) + payload.partialScore)
                }
            } else {
                // Opponent's answer
                _opponentAnswerResult.postValue(payload)
                _opponentAnswered.postValue(true)
                // Check if I have also answered
                if (_hasAnsweredCurrentQuestion.value == true) {
                    // Both answered, waiting for NEXT_QUESTION
                    _waitingForOpponent.postValue(false)
                } else {
                    // Opponent answered first, but I haven't yet
                    _waitingForOpponent.postValue(false)
                }

                // Update opponent score using partialScore
                if (payload.partialScore > 0.0) {
                    _opponentScore.postValue((_opponentScore.value ?: 0.0) + payload.partialScore)
                }
            }
        }

        repository.onGameOver = { payload ->
            Log.d(TAG, "Game over received! OpponentLeft: ${payload.opponentLeft}")
            Log.d(TAG, "Final scores: ${payload.finalScores}, Winner: ${payload.winnerId}")
            // Ensure we update LiveData on main thread (WebSocket may call from background thread)
            Handler(Looper.getMainLooper()).post {
                _gameOver.value = payload
                _waitingForOpponent.value = false
                _currentQuestion.value = null
            }
        }

        repository.onError = { error ->
            Log.e(TAG, "WebSocket error: $error")
            _errorMessage.postValue(error)
        }

        repository.onPlayerJoined = { roomStatus ->
            Log.d(TAG, "Player joined! Room status: $roomStatus")
            if (roomStatus == "READY") {
                _roomStatus.postValue(RoomStatus.READY)
            }
        }
    }

    /** Create a new room. Pass documentUrl when using uploaded PDF/Word (quizSourceType will be DOCUMENT, topic ignored). */
    fun createRoom(
            quizSourceType: QuizSourceType = QuizSourceType.TOPIC,
            topic: String? = "History",
            documentUrl: String? = null,
            difficulty: String = "Medium",
            timerPerQuestion: Int = 30
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            if (FirebaseAuth.getInstance().currentUser == null) {
                _isLoading.value = false
                _errorMessage.value =
                        getApplication<Application>().getString(R.string.multiplayer_error_sign_in_required)
                return@launch
            }

            val uid = SessionManager(getApplication()).getUserId() ?: Constants.TEMP_USER_ID_1
            val request =
                    RoomCreateRequest(
                            quizSourceType = if (documentUrl != null) QuizSourceType.DOCUMENT else quizSourceType,
                            topic = if (documentUrl != null) null else topic,
                            documentUrl = documentUrl,
                            difficulty = difficulty,
                            timerPerQuestion = timerPerQuestion,
                            userId = uid
                    )

            val result = repository.createRoom(request)
            _isLoading.value = false

            result
                    .onSuccess { response ->
                        _roomCode.value = response.roomCode
                        _roomStatus.value = response.status
                        _roomId.value = response.roomId
                        // Use assignedUserId from server (may differ from request)
                        _userId.value = response.assignedUserId ?: uid
                        _isHost.value = true

                        connectAndSubscribe(response.roomCode)
                    }
                    .onFailure { error ->
                        _errorMessage.value = formatRoomHttpError(error, R.string.multiplayer_error_create_room)
                    }
        }
    }

    /** Upload PDF/Word for room quiz. On success, uploadedDocumentId is set; use it when calling createRoom with document mode. */
    fun uploadDocumentForRoom(uri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val result = repository.uploadDocumentForRoom(uri)
            _isLoading.value = false
            result
                .onSuccess { documentId ->
                    _uploadedDocumentId.value = documentId
                }
                .onFailure { error ->
                    _errorMessage.value = "Upload failed: ${error.message}"
                }
        }
    }

    /** Clear the stored document id (e.g. when leaving create-room screen or after creating room). */
    fun clearUploadedDocumentId() {
        _uploadedDocumentId.value = null
    }

    /** Join an existing room */
    fun joinRoom(roomCode: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            if (FirebaseAuth.getInstance().currentUser == null) {
                _isLoading.value = false
                _errorMessage.value =
                        getApplication<Application>().getString(R.string.multiplayer_error_sign_in_required)
                return@launch
            }

            val uid = SessionManager(getApplication()).getUserId() ?: Constants.TEMP_USER_ID_2
            val result = repository.joinRoom(roomCode, uid)
            _isLoading.value = false

            result
                    .onSuccess { response ->
                        _roomCode.value = response.roomCode
                        _roomStatus.value = response.status
                        _roomId.value = response.roomId
                        // Use assignedUserId from server (may be userId_2 if same user joins twice)
                        _userId.value = response.assignedUserId ?: uid
                        _isHost.value = false

                        // Connect to WebSocket and subscribe
                        connectAndSubscribe(response.roomCode)
                    }
                    .onFailure { error ->
                        _errorMessage.value = formatRoomHttpError(error, R.string.multiplayer_error_join_room)
                    }
        }
    }

    private suspend fun connectAndSubscribe(roomCode: String) {
        repository.connectWebSocket()
        repository.subscribeToRoom(roomCode)
    }

    private fun formatRoomHttpError(error: Throwable, @StringRes fallbackPrefix: Int): String {
        val app = getApplication<Application>()
        val http = error.unwrapHttpException()
        if (http != null && http.code() == 401) {
            return app.getString(R.string.multiplayer_error_auth_401)
        }
        return "${app.getString(fallbackPrefix)}: ${error.message}"
    }

    private fun Throwable.unwrapHttpException(): HttpException? {
        var t: Throwable? = this
        while (t != null) {
            if (t is HttpException) return t
            t = t.cause
        }
        return null
    }
    
    /** Reconnect WebSocket and re-subscribe (for when moving to new Activity) */
    fun reconnectWebSocket(roomCode: String) {
        Log.d(TAG, "Reconnecting WebSocket for room: $roomCode")
        viewModelScope.launch {
            connectAndSubscribe(roomCode)
        }
    }
    
    /** Set room info (for when resuming in new Activity) */
    fun setRoomInfo(roomCode: String, roomId: Long, userId: String? = null) {
        Log.d(TAG, "Setting room info - Code: $roomCode, Id: $roomId, UserId: $userId")
        _roomCode.value = roomCode
        _roomId.value = roomId
        // Set user ID (use provided or default)
        _userId.value = userId ?: Constants.TEMP_USER_ID_1
    }
    
    /** Set question from Intent (backup when transitioning between Activities) */
    fun setQuestionFromIntent(questionIndex: Int, question: String, options: List<String>) {
        Log.d(TAG, "Setting question from Intent - Index: $questionIndex, Question: $question, Options: $options")
        val payload = NextQuestionPayload(questionIndex, question, options)
        _currentQuestion.value = payload
    }

    /** Start the game (host only) */
    fun startGame() {
        val roomId = _roomId.value ?: return
        val roomCode = _roomCode.value ?: return

        Log.d(TAG, "Starting game for room $roomId")
        repository.startGame(roomId, roomCode)
    }

    /** Leave game (quit) - other player will win */
    fun leaveGame() {
        val roomId = _roomId.value ?: return
        val roomCode = _roomCode.value ?: return
        val userId = _userId.value ?: return
        Log.d(TAG, "Leaving game - RoomId: $roomId")
        repository.leaveGame(roomId, roomCode, userId)
    }

    /** Called when per-question timer expires (no answer submitted) */
    fun markAnsweredByTimer() {
        _hasAnsweredCurrentQuestion.postValue(true)
    }

    /** Submit an answer */
    fun submitAnswer(questionIndex: Int, selectedOption: Int, selectedOptions: List<Int>? = null) {
        val roomId = _roomId.value ?: return
        val roomCode = _roomCode.value ?: return
        val userId = _userId.value ?: return

        Log.d(TAG, "Submitting answer: Q$questionIndex, Option $selectedOption, MultiSelect=$selectedOptions")

        // Mark as answered immediately (UI feedback)
        _hasAnsweredCurrentQuestion.value = true

        repository.submitAnswer(roomId, roomCode, userId, questionIndex, selectedOption, selectedOptions)

        // Show waiting state if opponent hasn't answered yet
        if (_opponentAnswered.value != true) {
            _waitingForOpponent.value = true
        }
    }

    fun clearCurrentQuestion() {
        _currentQuestion.value = null
    }

    /** Getters for use in fragments (LiveData.value is not accessible from outside ViewModel) */
    fun getRoomCode(): String? = _roomCode.value
    fun getRoomId(): Long? = _roomId.value
    fun getUserId(): String? = _userId.value
    fun getIsHost(): Boolean = _isHost.value ?: false
    fun getTotalQuestions(): Int = _totalQuestionsInGame.value ?: 0
    fun getGameOver(): GameCompletedPayload? = _gameOver.value
    fun getCurrentQuestion(): NextQuestionPayload? = _currentQuestion.value

    /** Ordered lists for the multiplayer result screen (same shape as solo solutions). */
    fun getMultiplayerSolutionsQuestions(): List<Question> =
        multiplayerReviewQuestions.entries.sortedBy { it.key }.map { it.value }

    fun getMultiplayerSolutionsAnswers(): List<QuestionAnswerDto> =
        multiplayerReviewAnswers.entries.sortedBy { it.key }.map { it.value }

    private fun recordMultiplayerReview(payload: AnswerResultPayload) {
        val correct = payload.correctOptionIndices?.takeIf { it.isNotEmpty() } ?: return
        val snap = questionSnapshotsByIndex[payload.questionIndex] ?: return
        val qDto = if (correct.size > 1) {
            Question(
                correct = correct[0],
                correctAnswers = correct,
                question = snap.question,
                options = snap.options,
                sourceLabel = snap.sourceLabel,
                sourceYear = snap.sourceYear
            )
        } else {
            Question(
                correct = correct[0],
                correctAnswers = null,
                question = snap.question,
                options = snap.options,
                sourceLabel = snap.sourceLabel,
                sourceYear = snap.sourceYear
            )
        }
        multiplayerReviewQuestions[payload.questionIndex] = qDto

        val selList = payload.selectedOptions?.filter { it >= 0 }?.takeIf { it.isNotEmpty() }
        val answerDto = if (!selList.isNullOrEmpty()) {
            QuestionAnswerDto(selectedOption = -1, selectedOptions = selList)
        } else {
            QuestionAnswerDto(selectedOption = payload.selectedOption, selectedOptions = null)
        }
        multiplayerReviewAnswers[payload.questionIndex] = answerDto
    }

    /** My display name for multiplayer UI (from game-over payload or fallback). */
    fun getMyDisplayName(): String {
        val payload = _gameOver.value ?: return "You"
        val myId = _userId.value ?: return "You"
        return payload.playerDisplayNames?.get(myId)?.takeIf { it.isNotBlank() } ?: "You"
    }

    /** Opponent display name for multiplayer UI (from game-over payload or fallback). */
    fun getOpponentDisplayName(): String {
        val payload = _gameOver.value ?: return "Opponent"
        val myId = _userId.value ?: return "Opponent"
        val opponentId = payload.finalScores.keys.firstOrNull { it != myId } ?: return "Opponent"
        return payload.playerDisplayNames?.get(opponentId)?.takeIf { it.isNotBlank() } ?: "Opponent"
    }

    /** Reset for new game */
    fun reset() {
        repository.disconnectWebSocket()
        _roomCode.value = null
        _roomId.value = null
        _roomStatus.value = null
        _currentQuestion.value = null
        _gameOver.value = null
        _userId.value = null
        _isHost.value = false
        _gameStarting.value = false
        _totalQuestionsInGame.value = 0
        _myScore.value = 0.0
        _opponentScore.value = 0.0
        _waitingForOpponent.value = false
        _hasAnsweredCurrentQuestion.value = false
        _opponentAnswered.value = false
        _myAnswerResult.value = null
        _opponentAnswerResult.value = null
        _errorMessage.value = null
        _isConnected.value = false
        questionSnapshotsByIndex.clear()
        multiplayerReviewQuestions.clear()
        multiplayerReviewAnswers.clear()
    }

    override fun onCleared() {
        super.onCleared()
        repository.disconnectWebSocket()
    }

    companion object {
        private const val TAG = "MultiplayerViewModel"
    }
}
