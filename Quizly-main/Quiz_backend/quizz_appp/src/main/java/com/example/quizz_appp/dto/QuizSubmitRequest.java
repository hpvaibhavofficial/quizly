package com.example.quizz_appp.dto;

import java.util.List;

public class QuizSubmitRequest {

    private String category;
    private List<QuestionAnswerDTO> questions;

    /** Per-question time limit the user played with (for normalization). Default 30. */
    private Integer timerSecondsPerQuestion;

    /** SOLO | CUSTOM | ONE_V_ONE — affects mode multiplier. */
    private String quizMode;

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<QuestionAnswerDTO> getQuestions() {
        return questions;
    }

    public void setQuestions(List<QuestionAnswerDTO> questions) {
        this.questions = questions;
    }

    public Integer getTimerSecondsPerQuestion() {
        return timerSecondsPerQuestion;
    }

    public void setTimerSecondsPerQuestion(Integer timerSecondsPerQuestion) {
        this.timerSecondsPerQuestion = timerSecondsPerQuestion;
    }

    public String getQuizMode() {
        return quizMode;
    }

    public void setQuizMode(String quizMode) {
        this.quizMode = quizMode;
    }
}

