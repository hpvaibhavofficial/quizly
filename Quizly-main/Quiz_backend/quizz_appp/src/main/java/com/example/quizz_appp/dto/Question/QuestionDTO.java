package com.example.quizz_appp.dto.Question;

import java.util.List;

public class QuestionDTO {
    private String question;
    private List<String> options;
    private int correctAnswer;
    /** When present with more than one index, question expects multiple selections. */
    private List<Integer> correctAnswers;
    private double marks;
    private double negativeMarks;
    /** Optional PYQ / source line when verifiable (curated or explicit scope). */
    private String sourceLabel;
    private Integer sourceYear;

    /** No-args constructor for JSON deserialization (e.g. from Python AI service). */
    public QuestionDTO() {
    }

    public QuestionDTO(int correctAnswer, String question, List<String> options) {
        this.correctAnswer = correctAnswer;
        this.question = question;
        this.options = options;
    }

    // Getters
    public String getQuestion() {
        return question;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getCorrectAnswer() {
        return correctAnswer;
    }

    public double getMarks() {
        return marks;
    }

    public double getNegativeMarks() {
        return negativeMarks;
    }

    // Setters
    public void setQuestion(String question) {
        this.question = question;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public void setCorrectAnswer(int correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public List<Integer> getCorrectAnswers() {
        return correctAnswers;
    }

    public void setCorrectAnswers(List<Integer> correctAnswers) {
        this.correctAnswers = correctAnswers;
    }

    public void setMarks(double marks) {
        this.marks = marks;
    }

    public void setNegativeMarks(double negativeMarks) {
        this.negativeMarks = negativeMarks;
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