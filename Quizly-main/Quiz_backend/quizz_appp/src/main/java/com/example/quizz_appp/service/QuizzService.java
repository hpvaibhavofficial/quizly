package com.example.quizz_appp.service;


import com.example.quizz_appp.dto.QuestionAnswerDTO;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class QuizzService {

    public int evaluateQuiz(List<QuestionAnswerDTO> questions) {

        int score = 0;

        for (QuestionAnswerDTO q : questions) {
            if (isAnswerCorrect(q)) {
                score++;
            }
        }
        return score;
    }

    public static boolean isAnswerCorrect(QuestionAnswerDTO q) {
        Set<Integer> correctSet = new HashSet<>();
        if (q.getCorrectOptions() != null && !q.getCorrectOptions().isEmpty()) {
            correctSet.addAll(q.getCorrectOptions());
        } else {
            correctSet.add(q.getCorrectOption());
        }

        Set<Integer> selectedSet = new HashSet<>();
        if (q.getSelectedOptions() != null && !q.getSelectedOptions().isEmpty()) {
            selectedSet.addAll(q.getSelectedOptions());
        } else if (q.getSelectedOption() >= 0) {
            selectedSet.add(q.getSelectedOption());
        }

        return correctSet.equals(selectedSet);
    }
}


