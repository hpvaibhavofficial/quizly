package com.example.quizz_appp.service;

import org.springframework.stereotype.Service;

/**
 * Fairness: accuracy × sublinear question weight × time pressure × mode multiplier.
 * Raw marks alone are not comparable when N or timer differ.
 */
@Service
public class NormalizedXpService {

    private static final double MODE_SOLO = 1.0;
    private static final double MODE_CUSTOM = 1.0;
    /** Slightly lower than solo so 1v1 farming is less attractive than studying. */
    private static final double MODE_1V1 = 0.85;

    /**
     * @param correct       number of correct answers
     * @param totalQuestions quiz size (>= 1)
     * @param secondsPerQuestion user-chosen or room setting (clamped)
     * @param quizMode      SOLO | CUSTOM | ONE_V_ONE
     */
    public long computeAttemptXp(int correct, int totalQuestions, int secondsPerQuestion, String quizMode) {
        if (totalQuestions <= 0 || correct < 0) {
            return 0L;
        }
        correct = Math.min(correct, totalQuestions);
        double accuracy = correct / (double) totalQuestions;

        // More questions ⇒ higher weight (sublinear).
        double nWeight = Math.log(1 + totalQuestions) / Math.log(2);

        // Shorter time per question ⇒ higher weight (baseline 30s).
        int t = Math.max(5, Math.min(secondsPerQuestion, 300));
        double timeWeight = 30.0 / t;

        double mode = switch (normalizeMode(quizMode)) {
            case CUSTOM -> MODE_CUSTOM;
            case ONE_V_ONE -> MODE_1V1;
            default -> MODE_SOLO;
        };

        double raw = 100.0 * accuracy * nWeight * timeWeight * mode;
        return Math.max(0L, Math.round(raw));
    }

    private enum ModeKind { SOLO, CUSTOM, ONE_V_ONE }

    private ModeKind normalizeMode(String quizMode) {
        if (quizMode == null || quizMode.isBlank()) {
            return ModeKind.SOLO;
        }
        String u = quizMode.trim().toUpperCase();
        if (u.contains("CUSTOM")) {
            return ModeKind.CUSTOM;
        }
        if (u.contains("1V1") || u.contains("ONE_V_ONE") || u.contains("MULTI")) {
            return ModeKind.ONE_V_ONE;
        }
        return ModeKind.SOLO;
    }
}
