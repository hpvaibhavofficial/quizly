package com.example.quizz_app.model

enum class QuizSourceType {
    TOPIC,
    DOCUMENT,
    /** Must match backend [com.example.quizz_appp.enums.QuizSourceType.CUSTOM_PROMPT] for JSON. */
    CUSTOM_PROMPT
}
