package com.example.quizz_appp.dto.vs;

import java.util.List;

public class NextQuestionPayload {

    private int questionIndex;
    private String question;
    private List<String> options;
    /** Per-question timer in seconds; same for both players (synced). */
    private int timerSeconds;
    /** How many options must be selected. 1 = single-select, >1 = multi-select (checkboxes). */
    private int correctAnswerCount;
    /** Optional PYQ / source chip (multiplayer). */
    private String sourceLabel;
    private Integer sourceYear;

    public NextQuestionPayload(int questionIndex, String question, List<String> options) {
        this(questionIndex, question, options, 30, 1, null, null);
    }

    public NextQuestionPayload(int questionIndex, String question, List<String> options, int timerSeconds) {
        this(questionIndex, question, options, timerSeconds, 1, null, null);
    }

    public NextQuestionPayload(int questionIndex, String question, List<String> options, int timerSeconds, int correctAnswerCount) {
        this(questionIndex, question, options, timerSeconds, correctAnswerCount, null, null);
    }

    public NextQuestionPayload(
            int questionIndex,
            String question,
            List<String> options,
            int timerSeconds,
            int correctAnswerCount,
            String sourceLabel,
            Integer sourceYear) {
        this.questionIndex = questionIndex;
        this.question = question;
        this.options = options;
        this.timerSeconds = timerSeconds;
        this.correctAnswerCount = correctAnswerCount;
        this.sourceLabel = sourceLabel;
        this.sourceYear = sourceYear;
    }

    public int getQuestionIndex() {
        return questionIndex;
    }

    public void setQuestionIndex(int questionIndex) {
        this.questionIndex = questionIndex;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public int getTimerSeconds() {
        return timerSeconds;
    }

    public void setTimerSeconds(int timerSeconds) {
        this.timerSeconds = timerSeconds;
    }

    public int getCorrectAnswerCount() {
        return correctAnswerCount;
    }

    public void setCorrectAnswerCount(int correctAnswerCount) {
        this.correctAnswerCount = correctAnswerCount;
    }

    public String getSourceLabel() {
        return sourceLabel;
    }

    public void setSourceLabel(String sourceLabel) {
        this.sourceLabel = sourceLabel;
    }

    public Integer getSourceYear() {
        return sourceYear;
    }

    public void setSourceYear(Integer sourceYear) {
        this.sourceYear = sourceYear;
    }
}
