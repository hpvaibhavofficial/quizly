package com.example.quizz_app.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.quizz_app.model.*
import com.example.quizz_app.remote.ApiService
import com.example.quizz_app.remote.FirebaseIdTokenProvider
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.remote.WebSocketManager
import com.example.quizz_app.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import retrofit2.HttpException
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

/**
 * Repository for multiplayer quiz operations
 * Handles both REST API calls (room management) and WebSocket communication (game events)
 */
class MultiplayerRepository(private val context: Context) {
    
    private val apiService: ApiService = RetrofitClient.create(context)
    private val webSocketManager = WebSocketManager()
    
    // WebSocket event callbacks
    var onConnectionChanged: ((Boolean) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onConnectionChanged = value
        }

    var onGameStarting: (() -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onGameStarting = value
        }

    var onStartQuestion: ((NextQuestionPayload) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onStartQuestion = value
        }
    
    var onNextQuestion: ((NextQuestionPayload) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onNextQuestion = value
        }
    
    var onAnswerResult: ((AnswerResultPayload) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onAnswerResult = value
        }
    
    var onGameOver: ((GameCompletedPayload) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onGameOver = value
        }

    var onPlayerJoined: ((String) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onPlayerJoined = value
        }
    
    var onError: ((String) -> Unit)? = null
        set(value) {
            field = value
            webSocketManager.onError = value
        }
    
    /**
     * Upload PDF/Word for room quiz. Returns documentId to pass as documentUrl when creating room.
     */
    suspend fun uploadDocumentForRoom(uri: Uri): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalArgumentException("Could not open file"))
                val tempFile = File(context.cacheDir, "room_doc_upload.tmp")
                FileOutputStream(tempFile).use { out -> input.copyTo(out) }
                input.close()
                val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val body = tempFile.asRequestBody(mimeType.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", tempFile.name, body)
                val response = apiService.uploadDocumentForRoom(part)
                tempFile.delete()
                Log.d(TAG, "Document uploaded, documentId=${response.documentId}")
                Result.success(response.documentId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upload document", e)
                Result.failure(e)
            }
        }
    }

    /**
     * Create a new multiplayer room
     */
    suspend fun createRoom(request: RoomCreateRequest): Result<RoomResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.createRoom(request)
                Log.d(TAG, "Room created: ${response.roomCode}")
                Result.success(response)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create room", e)
                Result.failure(enrichHttpFailure(e))
            }
        }
    }
    
    /**
     * Join an existing room
     */
    suspend fun joinRoom(roomCode: String, userId: String? = null): Result<RoomResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val request = RoomJoinRequest(roomCode = roomCode, userId = userId)
                val response = apiService.joinRoom(request)
                Log.d(TAG, "Joined room: ${response.roomCode}")
                Result.success(response)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to join room", e)
                Result.failure(enrichHttpFailure(e))
            }
        }
    }

    /** Include response body in the failure so UI/logs show server "message" (e.g. DB errors). */
    private fun enrichHttpFailure(e: Exception): Exception {
        if (e !is HttpException) return e
        val snippet = try {
            e.response()?.errorBody()?.string()?.take(500)?.trim()
        } catch (_: Exception) {
            null
        }
        return if (!snippet.isNullOrEmpty()) {
            Exception("HTTP ${e.code()}: $snippet", e)
        } else {
            e
        }
    }
    
    /**
     * Connect to WebSocket server with a **fresh** Firebase ID token (same as REST [AuthInterceptor]).
     * Stale prefs-only tokens caused handshake 401 after the REST token had been refreshed.
     */
    suspend fun connectWebSocket() = withContext(Dispatchers.IO) {
        val token = FirebaseIdTokenProvider.suspendGetFreshToken(SessionManager(context))
        webSocketManager.connect(authToken = token)
    }
    
    /**
     * Subscribe to room events
     */
    fun subscribeToRoom(roomCode: String) {
        webSocketManager.subscribeToRoom(roomCode)
    }
    
    /**
     * Start the game
     */
    fun startGame(roomId: Long, roomCode: String) {
        webSocketManager.sendStartGame(roomId, roomCode)
    }
    
    /**
     * Submit an answer
     */
    fun submitAnswer(
        roomId: Long,
        roomCode: String,
        userId: String,
        questionIndex: Int,
        selectedOption: Int,
        selectedOptions: List<Int>? = null
    ) {
        webSocketManager.sendAnswer(roomId, roomCode, userId, questionIndex, selectedOption, selectedOptions)
    }

    /**
     * Leave game (quit) - notifies server so the other player wins
     */
    fun leaveGame(roomId: Long, roomCode: String, userId: String) {
        webSocketManager.sendLeaveGame(roomId, roomCode, userId)
    }
    
    /**
     * Check if WebSocket is connected
     */
    fun isWebSocketConnected(): Boolean {
        return webSocketManager.isConnected
    }
    
    /**
     * Disconnect from WebSocket
     */
    fun disconnectWebSocket() {
        webSocketManager.disconnect()
    }
    
    companion object {
        private const val TAG = "MultiplayerRepository"
    }
}
