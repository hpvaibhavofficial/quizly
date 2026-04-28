package com.example.quizz_appp.dto.vs;

import java.util.List;

public class AnswerMessage {

    private Long roomId;
    private String roomCode;
    private String userId;
    private int questionIndex;
    /** Single-select answer index. -1 = timeout. For multi-select questions, use selectedOptions instead. */
    private int selectedOption;
    /** Multi-select answer indices (non-null when question requires multiple correct answers). */
    private List<Integer> selectedOptions;

    // Default Constructor
    public AnswerMessage() {
    }

    // Getters and Setters
    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public int getQuestionIndex() {
        return questionIndex;
    }

    public void setQuestionIndex(int questionIndex) {
        this.questionIndex = questionIndex;
    }

    public int getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(int selectedOption) {
        this.selectedOption = selectedOption;
    }

    public List<Integer> getSelectedOptions() {
        return selectedOptions;
    }

    public void setSelectedOptions(List<Integer> selectedOptions) {
        this.selectedOptions = selectedOptions;
    }

    /** Returns true if this is a multi-select submission. */
    public boolean isMultiSelect() {
        return selectedOptions != null && !selectedOptions.isEmpty();
    }
}
