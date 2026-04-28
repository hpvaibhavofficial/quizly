package com.example.quizz_app.model

/** Must stay in sync with backend [com.example.quizz_appp.enums.RoomStatus]. */
enum class RoomStatus {
    WAITING,
    READY,
    COUNTDOWN,
    ACTIVE,
    COMPLETED,
    EXPIRED
}
