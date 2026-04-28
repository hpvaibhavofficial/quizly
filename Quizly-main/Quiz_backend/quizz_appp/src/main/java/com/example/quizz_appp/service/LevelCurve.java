package com.example.quizz_appp.service;

/**
 * Matches {@code HomeFragment.calculateLevel} / {@code getXpForLevel} in the Android app.
 */
public final class LevelCurve {

    private LevelCurve() {}

    public static int calculateLevel(long totalXp) {
        int level = 1;
        long xpNeeded = 100L;
        long total = 0L;
        while (total + xpNeeded <= totalXp) {
            total += xpNeeded;
            level++;
            xpNeeded = (long) (xpNeeded * 1.2);
        }
        return level;
    }

    /** Cumulative XP required to reach {@code level} (level 1 = 0). */
    public static long getXpForLevel(int level) {
        if (level <= 1) {
            return 0L;
        }
        long xpNeeded = 100L;
        long total = 0L;
        for (int i = 1; i < level; i++) {
            total += xpNeeded;
            xpNeeded = (long) (xpNeeded * 1.2);
        }
        return total;
    }

    public static long xpIntoCurrentLevel(long totalXp) {
        int level = calculateLevel(totalXp);
        return totalXp - getXpForLevel(level);
    }

    public static long xpRequiredForLevelSpan(int level) {
        return getXpForLevel(level + 1) - getXpForLevel(level);
    }
}
