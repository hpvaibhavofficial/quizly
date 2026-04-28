package com.example.quizz_appp.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "room_questions")
public class RoomQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long roomId;

    private int questionIndex;

    private String question;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_question_options", joinColumns = @JoinColumn(name = "room_question_id"))
    @Column(name = "option_text")
    private List<String> options;

    private int correctAnswer;

    /** When non-null and size > 1, question requires multi-select (checkboxes + Submit). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_question_correct_answers", joinColumns = @JoinColumn(name = "room_question_id"))
    @Column(name = "correct_answer_index")
    private List<Integer> correctAnswers;

    @Column(length = 255)
    private String sourceLabel;

    private Integer sourceYear;

    // Default Constructor
    public RoomQuestion() {
    }

    // Parameterized Constructor
    public RoomQuestion(Long roomId, int questionIndex, String question, List<String> options, int correctAnswer) {
        this.roomId = roomId;
        this.questionIndex = questionIndex;
        this.question = question;
        this.options = options;
        this.correctAnswer = correctAnswer;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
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

    public int getCorrectAnswer() {
        return correctAnswer;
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

    /** Returns all correct option indices. Falls back to single correctAnswer if correctAnswers is empty. */
    public List<Integer> getCorrectAnswerSet() {
        if (correctAnswers != null && !correctAnswers.isEmpty()) {
            return correctAnswers;
        }
        return List.of(correctAnswer);
    }

    public boolean isMultiSelect() {
        return correctAnswers != null && correctAnswers.size() > 1;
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