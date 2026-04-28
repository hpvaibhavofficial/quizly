package com.example.quizz_appp.Controller;


import com.example.quizz_appp.dto.QuizSubmitRequest;
import com.example.quizz_appp.dto.QuizSubmitResponse;
import com.example.quizz_appp.dto.TopicStatsDTO;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.service.QuizAttemptService;
import com.example.quizz_appp.service.TopicLeaderboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/quizzsection")
public class QuizzSubmissionController {

    private final QuizAttemptService quizAttemptService;
    private final TopicLeaderboardService topicLeaderboardService;

    public QuizzSubmissionController(QuizAttemptService quizAttemptService,
                                     TopicLeaderboardService topicLeaderboardService) {
        this.quizAttemptService = quizAttemptService;
        this.topicLeaderboardService = topicLeaderboardService;
    }

    @PostMapping("/submit")
    public ResponseEntity<QuizSubmitResponse> submitQuiz(
            Authentication authentication,
            @RequestBody QuizSubmitRequest request) {

        User user = (User) authentication.getPrincipal();

        QuizSubmitResponse body = quizAttemptService.submitQuiz(user, request);

        return ResponseEntity.ok(body);
    }

    /**
     * Local topic leaderboard (same bucket as submit): category + question count, SOLO only.
     * Lets the client refresh the Leaderboard tab without re-posting the attempt.
     */
    @GetMapping("/topic-stats")
    public ResponseEntity<TopicStatsDTO> getTopicStats(
            Authentication authentication,
            @RequestParam String category,
            @RequestParam int totalQuestions) {
        User user = (User) authentication.getPrincipal();
        TopicStatsDTO dto = topicLeaderboardService.computeTopicStats(
                user.getId(), category, totalQuestions, "SOLO");
        if (dto == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(dto);
    }
}
