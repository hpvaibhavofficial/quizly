package com.example.quizz_appp.service;

import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class UserProgressService {

    private final UserRepository userRepository;

    public UserProgressService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * After a solo or custom quiz is submitted and persisted.
     */
    @Transactional
    public void addSoloOrCustomQuizXp(Long userId, long xpEarned, int correct, int totalQuestions) {
        if (userId == null || xpEarned < 0) {
            return;
        }
        int corr = Math.max(0, correct);
        int tq = Math.max(0, totalQuestions);
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;

        user.setTotalNormalizedXp(user.getTotalNormalizedXp() + xpEarned);
        user.setPoints(user.getPoints() + xpEarned);
        user.setQuizAttemptsCount(user.getQuizAttemptsCount() + 1);
        user.setTotalCorrectAnswers(user.getTotalCorrectAnswers() + corr);
        user.setTotalQuestionsAnswered(user.getTotalQuestionsAnswered() + tq);
        applyDailyStreak(user, LocalDate.now());
        userRepository.save(user);
    }

    /**
     * After a 1v1 match completes (each player once).
     */
    @Transactional
    public void addOneVsOneXp(String firebaseUid, long xpEarned, int correct, int totalQuestions) {
        String uid = normalizeFirebaseUid(firebaseUid);
        if (uid == null || xpEarned < 0) {
            return;
        }
        int corr = Math.max(0, correct);
        int tq = Math.max(0, totalQuestions);
        User user = userRepository.findByFirebaseUid(uid).orElse(null);
        if (user == null) return;

        user.setTotalNormalizedXp(user.getTotalNormalizedXp() + xpEarned);
        user.setPoints(user.getPoints() + xpEarned);
        user.setMultiplayerMatchesPlayed(user.getMultiplayerMatchesPlayed() + 1);
        user.setTotalCorrectAnswers(user.getTotalCorrectAnswers() + corr);
        user.setTotalQuestionsAnswered(user.getTotalQuestionsAnswered() + tq);
        applyDailyStreak(user, LocalDate.now());
        userRepository.save(user);
    }

    private static void applyDailyStreak(User user, LocalDate today) {
        LocalDate last = user.getLastQuizActivityDate();
        if (last == null) {
            user.setCurrentStreakDays(1);
        } else if (last.equals(today)) {
            // already counted today; keep current streak unchanged
        } else if (last.plusDays(1).equals(today)) {
            user.setCurrentStreakDays(user.getCurrentStreakDays() + 1);
        } else {
            user.setCurrentStreakDays(1);
        }

        if (user.getCurrentStreakDays() > user.getBestStreakDays()) {
            user.setBestStreakDays(user.getCurrentStreakDays());
        }
        user.setLastQuizActivityDate(today);
    }

    public static String normalizeFirebaseUid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        if (s.endsWith("_2")) {
            return s.substring(0, s.length() - 2);
        }
        return s;
    }
}
