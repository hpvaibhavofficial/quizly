package com.example.quizz_appp.dto.Score;

import java.util.List;

public class QuizScoreRequest {
    private boolean examMode;
    private boolean negativeMarkingRequested;
    private List<QuestionAttemptDTO> attempts;

    public boolean isExamMode() {
        return examMode;
    }

    public void setExamMode(boolean examMode) {
        this.examMode = examMode;
    }

    public boolean isNegativeMarkingRequested() {
        return negativeMarkingRequested;
    }

    public void setNegativeMarkingRequested(boolean negativeMarkingRequested) {
        this.negativeMarkingRequested = negativeMarkingRequested;
    }

    public List<QuestionAttemptDTO> getAttempts() {
        return attempts;
    }

    public void setAttempts(List<QuestionAttemptDTO> attempts) {
        this.attempts = attempts;
    }
}

