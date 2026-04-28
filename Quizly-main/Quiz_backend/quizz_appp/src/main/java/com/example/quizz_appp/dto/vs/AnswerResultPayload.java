package com.example.quizz_appp.dto.vs;

import java.util.Collections;
import java.util.List;

public class AnswerResultPayload {

    private String userId;
    private int questionIndex;
    private int selectedOption;
    private boolean correct;
    /** Partial score awarded (0.0–1.0). 1.0 = full marks, 0.0–1.0 = partial, 0.0 = wrong. */
    private double partialScore;
    /** All correct option indices for this question (same for every player). */
    private List<Integer> correctOptionIndices;
    /** This player's selected indices; empty if timeout / no selection. Single-select uses one element. */
    private List<Integer> selectedOptions;

    public AnswerResultPayload(
            String userId,
            int questionIndex,
            int selectedOption,
            boolean correct,
            double partialScore,
            List<Integer> correctOptionIndices,
            List<Integer> selectedOptions) {
        this.userId = userId;
        this.questionIndex = questionIndex;
        this.selectedOption = selectedOption;
        this.correct = correct;
        this.partialScore = partialScore;
        this.correctOptionIndices = correctOptionIndices != null ? correctOptionIndices : Collections.emptyList();
        this.selectedOptions = selectedOptions != null ? selectedOptions : Collections.emptyList();
    }

    // Getters
    public String getUserId() {
        return userId;
    }

    public int getQuestionIndex() {
        return questionIndex;
    }

    public int getSelectedOption() {
        return selectedOption;
    }

    public boolean isCorrect() {
        return correct;
    }

    public double getPartialScore() {
        return partialScore;
    }

    public List<Integer> getCorrectOptionIndices() {
        return correctOptionIndices;
    }

    public List<Integer> getSelectedOptions() {
        return selectedOptions;
    }
}
