package com.example.quizz_app.remote

import com.example.quizz_app.dto.QuizResponse
import com.example.quizz_app.dto.QuizScoreRequest
import com.example.quizz_app.dto.QuizScoreResponse
import com.example.quizz_app.dto.QuizSubmitRequest
import com.example.quizz_app.dto.QuizSubmitResponse
import com.example.quizz_app.dto.TopicStatsDto
import com.example.quizz_app.model.RoomCreateRequest
import com.example.quizz_app.model.RoomJoinRequest
import com.example.quizz_app.model.RoomResponse
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

data class AIStatusResponse(
    val aiEnabled: Boolean,
    val serviceHealthy: Boolean,
    val status: String
)

data class LeaderboardEntryResponse(
    val rank: Int,
    val displayName: String,
    val publicUserId: String? = null,
    val wins: Int,
    val points: Long,
    val accuracyPercent: Double = 0.0,
    val quizAttemptsCount: Int = 0,
    val multiplayerMatchesPlayed: Int = 0,
    val level: Int = 1,
    val totalQuestionsAnswered: Long = 0L,
    val accountPoints: Long = 0L,
    /** Server-computed; do not derive level/XP bar on device. */
    val xpIntoCurrentLevel: Long = 0L,
    val xpRequiredInCurrentLevel: Long = 100L,
    val streakDays: Int = 0
)

data class LeaderboardResponse(
    val topPlayers: List<LeaderboardEntryResponse>,
    val currentUser: LeaderboardEntryResponse?,
    val currentUserRank: Int
)

data class UpdateProfileRequest(val displayName: String)

data class OnboardingCompleteRequest(val languageTag: String)

data class DocumentUploadResponse(val documentId: String)

data class FcmTokenRequest(val token: String)

data class InAppNotificationDto(
    val id: Long,
    val title: String,
    val body: String,
    val messageType: String,
    val createdAt: String?,
    val readAt: String?
)

data class NotificationsResponseDto(
    val items: List<InAppNotificationDto>,
    val unreadCount: Long
)

data class MarkNotificationsReadRequest(val ids: List<Long>)

interface ApiService {

    @GET("me")
    suspend fun me(): MeResponse

    @PATCH("me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): MeResponse

    @PATCH("me/onboarding")
    suspend fun completeOnboarding(@Body body: OnboardingCompleteRequest): MeResponse

    @PATCH("me/fcm-token")
    suspend fun registerFcmToken(@Body body: FcmTokenRequest)

    @GET("me/notifications")
    suspend fun getNotifications(@Query("limit") limit: Int = 50): NotificationsResponseDto

    @PATCH("me/notifications/read")
    suspend fun markNotificationsRead(@Body body: MarkNotificationsReadRequest)

    @GET("qizzsection/start")
    suspend fun startQuiz(
        @Query("category") category: String,
        @Query("questionCount") questionCount: Int = 10,
        @Query("difficulty") difficulty: String = "medium",
        @Query("useAI") useAI: Boolean = true,
        @Query("examMode") examMode: Boolean = false,
        @Query("negativeMarkingRequested") negativeMarkingRequested: Boolean = false,
        @Query("reasoningOnly") reasoningOnly: Boolean = false,
        @Query("tone") tone: String = "exam"
    ): QuizResponse
    
    @GET("qizzsection/ai-status")
    suspend fun getAIStatus(): AIStatusResponse
    
    // Leaderboard
    @GET("leaderboard")
    suspend fun getLeaderboard(
        @Query("userId") userId: String? = null
    ): LeaderboardResponse
    
    // Multiplayer Room Management
    @POST("1v1/room/create")
    suspend fun createRoom(@Body request: RoomCreateRequest): RoomResponse
    
    @POST("1v1/room/join")
    suspend fun joinRoom(@Body request: RoomJoinRequest): RoomResponse

    /** Upload PDF/Word for multiplayer room quiz. Returns documentId to pass as documentUrl in createRoom. */
    @Multipart
    @POST("1v1/room/upload-document")
    suspend fun uploadDocumentForRoom(@Part file: MultipartBody.Part): DocumentUploadResponse

    /** Custom quiz: generate questions from uploaded PDF */
    @Multipart
    @POST("qizzsection/from-pdf")
    suspend fun uploadPdfForQuiz(
        @Part file: MultipartBody.Part,
        @Query("questionCount") questionCount: Int = 10,
        @Query("difficulty") difficulty: String = "medium"
    ): QuizResponse

    /** Server-side exam scoring (marks + optional negative marking). No auth required. */
    @POST("qizzsection/score")
    suspend fun scoreQuiz(@Body body: QuizScoreRequest): QuizScoreResponse

    /**
     * Persist solo quiz attempt and update normalized XP. Requires Firebase JWT (401 if anonymous).
     */
    @POST("quizzsection/submit")
    suspend fun submitQuiz(@Body body: QuizSubmitRequest): QuizSubmitResponse

    /** Same bucket as submit: SOLO + category + question count. Requires auth. */
    @GET("quizzsection/topic-stats")
    suspend fun getTopicStats(
        @Query("category") category: String,
        @Query("totalQuestions") totalQuestions: Int
    ): TopicStatsDto
}

