package com.example.quizz_app.utils

import com.example.quizz_app.BuildConfig

object Constants {
    // Base URLs - BuildConfig (debug defaults to Railway for real devices; local emulator via quiz.dev.local in local.properties)
    val BASE_URL: String = BuildConfig.BASE_URL
    val WS_URL: String = BuildConfig.WS_URL
    
    // REST API Endpoints
    const val ROOM_CREATE = "1v1/room/create"
    const val ROOM_JOIN = "1v1/room/join"
    /** Solo: server-side exam scoring (see [com.example.quizz_app.remote.ApiService.scoreQuiz]) */
    const val QUIZ_SCORE = "qizzsection/score"
    /** Solo: persist attempt + points — auth required (see [com.example.quizz_app.remote.ApiService.submitQuiz]) */
    const val QUIZ_SUBMIT = "quizzsection/submit"
    
    // WebSocket Destinations (client sends to these)
    const val WS_SEND_START = "/app/start"
    const val WS_SEND_ANSWER = "/app/answer"
    const val WS_SEND_LEAVE = "/app/leave"
    
    // WebSocket Topics (client subscribes to these)
    fun getWsRoomTopic(roomCode: String) = "/topic/room/$roomCode"
    
    // Temporary User IDs (for testing without full auth integration)
    const val TEMP_USER_ID_1 = "USER_1"
    const val TEMP_USER_ID_2 = "USER_2"
}