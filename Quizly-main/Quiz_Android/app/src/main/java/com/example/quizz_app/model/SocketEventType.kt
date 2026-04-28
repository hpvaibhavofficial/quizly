package com.example.quizz_app.model

enum class SocketEventType {
    COUNTDOWN,
    /** Broadcast to all players immediately when host hits Start — before AI generation. */
    GAME_STARTING,
    START_QUESTION,
    ANSWER_RESULT,
    NEXT_QUESTION,
    GAME_OVER,
    PLAYER_JOINED
}
