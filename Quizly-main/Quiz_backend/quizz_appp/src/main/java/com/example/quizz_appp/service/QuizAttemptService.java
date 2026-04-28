package com.example.quizz_appp.service;

import com.example.quizz_appp.dto.QuizSubmitRequest;
import com.example.quizz_appp.dto.QuizSubmitResponse;
import com.example.quizz_appp.dto.TopicStatsDTO;
import com.example.quizz_appp.entity.QuizzAttempt;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.repository.QuizzAttemptRepository;
import com.example.quizz_appp.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class QuizAttemptService {

    private static final Logger log = LoggerFactory.getLogger(QuizAttemptService.class);

    private final QuizzAttemptRepository quizAttemptRepository;
    private final QuizzService quizService;
    private final NormalizedXpService normalizedXpService;
    private final UserProgressService userProgressService;
    private final UserRepository userRepository;
    private final TopicLeaderboardService topicLeaderboardService;

    public QuizAttemptService(QuizzAttemptRepository quizAttemptRepository,
                              QuizzService quizService,
                              NormalizedXpService normalizedXpService,
                              UserProgressService userProgressService,
                              UserRepository userRepository,
                              TopicLeaderboardService topicLeaderboardService) {
        this.quizAttemptRepository = quizAttemptRepository;
        this.quizService = quizService;
        this.normalizedXpService = normalizedXpService;
        this.userProgressService = userProgressService;
        this.userRepository = userRepository;
        this.topicLeaderboardService = topicLeaderboardService;
    }

    @Transactional
    public QuizSubmitResponse submitQuiz(User user, QuizSubmitRequest request) {
        try {
            return submitQuizInternal(user, request);
        } catch (Exception e) {
            log.error("submitQuiz failed for user id={}, firebaseUid={}: {}",
                    user != null ? user.getId() : null,
                    user != null ? user.getFirebaseUid() : null,
                    e.getMessage(), e);
            throw e;
        }
    }

    private QuizSubmitResponse submitQuizInternal(User user, QuizSubmitRequest request) {

        int score = quizService.evaluateQuiz(request.getQuestions());
        List<?> qs = request.getQuestions();
        int totalQuestions = qs != null ? qs.size() : 0;
        if (totalQuestions <= 0) {
            totalQuestions = Math.max(score, 1);
        }

        int timerSec = request.getTimerSecondsPerQuestion() != null
                ? request.getTimerSecondsPerQuestion()
                : 30;
        String mode = request.getQuizMode() != null && !request.getQuizMode().isBlank()
                ? request.getQuizMode()
                : "SOLO";

        long xp = normalizedXpService.computeAttemptXp(score, totalQuestions, timerSec, mode);

        QuizzAttempt attempt = new QuizzAttempt();
        attempt.setUser(user);
        attempt.setScore(score);
        attempt.setTotalQuestions(totalQuestions);
        attempt.setCategory(request.getCategory());
        attempt.setAttemptedAt(LocalDateTime.now());
        attempt.setNormalizedXpEarned(xp);
        attempt.setSecondsPerQuestion(timerSec);
        attempt.setQuizMode(mode);

        quizAttemptRepository.save(attempt);

        userProgressService.addSoloOrCustomQuizXp(user.getId(), xp, score, totalQuestions);

        User updated = userRepository.findById(user.getId()).orElse(user);
        double accuracy = totalQuestions > 0 ? (score * 100.0) / totalQuestions : 0.0;
        int levelAfter = LevelCurve.calculateLevel(updated.getTotalNormalizedXp());

        TopicStatsDTO topicStats = topicLeaderboardService.computeTopicStats(
                user.getId(),
                request.getCategory(),
                totalQuestions,
                mode
        );

        return new QuizSubmitResponse(
                score,
                totalQuestions,
                score,
                Math.round(accuracy * 10.0) / 10.0,
                xp,
                updated.getTotalNormalizedXp(),
                levelAfter,
                updated.getPoints(),
                topicStats
        );
    }
}
