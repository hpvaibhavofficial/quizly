package com.example.quizz_appp.enums;


public enum SocketEventType {
    COUNTDOWN,
    /** Broadcast to all players immediately when the host hits Start — before AI generation begins. */
    GAME_STARTING,
    START_QUESTION,
    ANSWER_RESULT,
    NEXT_QUESTION,
    GAME_OVER,
    PLAYER_JOINED
}

