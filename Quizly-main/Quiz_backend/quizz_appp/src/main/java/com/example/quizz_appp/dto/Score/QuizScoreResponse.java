package com.example.quizz_appp.dto.Score;

public class QuizScoreResponse {
    private int totalQuestions;
    private int correctCount;
    private int wrongCount;
    private int unansweredCount;
    private double totalMarks;
    private boolean negativeMarkingApplied;

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    public int getWrongCount() {
        return wrongCount;
    }

    public void setWrongCount(int wrongCount) {
        this.wrongCount = wrongCount;
    }

    public int getUnansweredCount() {
        return unansweredCount;
    }

    public void setUnansweredCount(int unansweredCount) {
        this.unansweredCount = unansweredCount;
    }

    public double getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(double totalMarks) {
        this.totalMarks = totalMarks;
    }

    public boolean isNegativeMarkingApplied() {
        return negativeMarkingApplied;
    }

    public void setNegativeMarkingApplied(boolean negativeMarkingApplied) {
        this.negativeMarkingApplied = negativeMarkingApplied;
    }
}

