package com.example.quizz_appp.service;

import com.example.quizz_appp.dto.TopicLeaderboardEntryDTO;
import com.example.quizz_appp.dto.TopicStatsDTO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Local leaderboard for static (SOLO) quizzes: bucket = same {@code category} + {@code totalQuestions}.
 * Users ranked by best raw score in the bucket; tie-break: lower internal user id first.
 */
@Service
public class TopicLeaderboardService {

    private static final int TOP_LIMIT = 50;

    private final JdbcTemplate jdbcTemplate;

    public TopicLeaderboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * @return null if not SOLO or category blank.
     */
    public TopicStatsDTO computeTopicStats(Long userId, String category, int totalQuestions, String quizMode) {
        if (category == null || category.isBlank()) {
            return null;
        }
        if (!"SOLO".equalsIgnoreCase(Objects.requireNonNullElse(quizMode, ""))) {
            return null;
        }

        Double avgScore = jdbcTemplate.query(
                "SELECT AVG(a.score) FROM quiz_attempts a "
                        + "WHERE a.category = ? AND a.quiz_mode = 'SOLO' AND a.total_questions = ?",
                rs -> rs.next() ? (rs.getObject(1) != null ? rs.getDouble(1) : null) : null,
                category,
                totalQuestions
        );
        Integer bestEver = jdbcTemplate.query(
                "SELECT MAX(a.score) FROM quiz_attempts a "
                        + "WHERE a.category = ? AND a.quiz_mode = 'SOLO' AND a.total_questions = ?",
                rs -> rs.next() && rs.getObject(1) != null ? rs.getInt(1) : null,
                category,
                totalQuestions
        );

        List<UserBest> sorted = jdbcTemplate.query(
                "SELECT a.user_id, MAX(a.score) FROM quiz_attempts a "
                        + "WHERE a.category = ? AND a.quiz_mode = 'SOLO' AND a.total_questions = ? "
                        + "GROUP BY a.user_id",
                (rs, rowNum) -> new UserBest(rs.getLong(1), rs.getInt(2)),
                category,
                totalQuestions
        );
        sorted.sort(Comparator
                .comparingInt(UserBest::bestScore).reversed()
                .thenComparingLong(UserBest::userId));

        TopicStatsDTO dto = new TopicStatsDTO();
        int n = sorted.size();
        dto.setTotalParticipants(n);
        dto.setAverageScoreAcrossAttempts(avgScore != null && !avgScore.isNaN() ? round1(avgScore) : 0.0);
        dto.setBestScoreInTopic(bestEver != null ? bestEver : 0);

        if (n == 0) {
            dto.setUserRank(1);
            dto.setPercentilePlayersBelowYou(0.0);
            dto.setTopEntries(List.of());
            return dto;
        }

        int[] rankAt = new int[n];
        for (int i = 0; i < n; i++) {
            if (i == 0) {
                rankAt[i] = 1;
            } else {
                UserBest cur = sorted.get(i);
                UserBest prev = sorted.get(i - 1);
                if (cur.bestScore == prev.bestScore) {
                    rankAt[i] = rankAt[i - 1];
                } else {
                    rankAt[i] = i + 1;
                }
            }
        }

        int userRank = n;
        int myBest = 0;
        for (int i = 0; i < n; i++) {
            if (sorted.get(i).userId == userId) {
                userRank = rankAt[i];
                myBest = sorted.get(i).bestScore;
                break;
            }
        }
        dto.setUserRank(userRank);

        final int bestForPct = myBest;
        long strictlyBelow = sorted.stream().filter(ub -> ub.bestScore < bestForPct).count();
        dto.setPercentilePlayersBelowYou(round1(n > 0 ? (100.0 * strictlyBelow) / n : 0.0));

        dto.setTopEntries(buildTopEntries(sorted, rankAt, userId));

        return dto;
    }

    private List<TopicLeaderboardEntryDTO> buildTopEntries(List<UserBest> sorted, int[] rankAt, long currentUserId) {
        int limit = Math.min(TOP_LIMIT, sorted.size());
        if (limit == 0) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < limit; i++) {
            ids.add(sorted.get(i).userId);
        }
        String inClause = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        String sql = "SELECT id, COALESCE(NULLIF(TRIM(display_name), ''), 'Player') AS dn, public_user_id FROM users WHERE id IN ("
                + inClause + ")";
        Map<Long, String[]> names = jdbcTemplate.query(sql, rs -> {
            Map<Long, String[]> m = new HashMap<>();
            while (rs.next()) {
                m.put(rs.getLong("id"), new String[]{
                        rs.getString("dn"),
                        rs.getString("public_user_id") != null ? rs.getString("public_user_id") : "—"
                });
            }
            return m;
        }, ids.toArray());

        List<TopicLeaderboardEntryDTO> out = new ArrayList<>();
        for (int i = 0; i < limit; i++) {
            UserBest ub = sorted.get(i);
            String[] nn = names.get(ub.userId);
            String dn = nn != null ? nn[0] : "Player";
            String pub = nn != null ? nn[1] : "—";
            out.add(new TopicLeaderboardEntryDTO(
                    rankAt[i], dn, pub, ub.bestScore, ub.userId == currentUserId));
        }
        return out;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private record UserBest(long userId, int bestScore) {}
}
