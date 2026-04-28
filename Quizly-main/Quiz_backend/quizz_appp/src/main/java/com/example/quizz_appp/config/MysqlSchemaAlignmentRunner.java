package com.example.quizz_appp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Hibernate {@code ddl-auto=update} often does not widen an existing VARCHAR column to TEXT.
 * Long multiplayer topic strings then cause "Data too long for column 'topic'" → HTTP 500.
 * This runs once at startup on MySQL and aligns the column.
 */
@Component
@Order(5)
public class MysqlSchemaAlignmentRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MysqlSchemaAlignmentRunner.class);

    private final DataSource dataSource;

    public MysqlSchemaAlignmentRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection c = dataSource.getConnection()) {
            String url = c.getMetaData().getURL();
            if (url == null || !url.toLowerCase().contains("mysql")) {
                return;
            }
        } catch (Exception e) {
            log.debug("Skipping MySQL schema alignment: {}", e.getMessage());
            return;
        }

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        try {
            jdbc.execute("ALTER TABLE rooms MODIFY COLUMN `topic` TEXT");
            log.info("MySQL: ensured rooms.topic is TEXT");
        } catch (Exception e) {
            log.warn("MySQL: could not ALTER rooms.topic to TEXT (table missing or already TEXT): {}", e.getMessage());
        }

        alignRoomPlayersUserIdColumn(jdbc);
        alignUsersTableColumns(jdbc);
        alignQuizAttemptsTableColumns(jdbc);
        alignRoomQuestionsColumns(jdbc);
    }

    /** Optional PYQ / source metadata on multiplayer questions. */
    private void alignRoomQuestionsColumns(JdbcTemplate jdbc) {
        try {
            List<String> cols = new ArrayList<>(jdbc.queryForList(
                    "SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'room_questions'",
                    String.class));
            if (cols.isEmpty()) {
                return;
            }
            addRoomQuestionsColumnIfMissing(jdbc, cols, "source_label", "VARCHAR(255) NULL");
            addRoomQuestionsColumnIfMissing(jdbc, cols, "source_year", "INT NULL");
        } catch (Exception e) {
            log.warn("MySQL: room_questions alignment skipped: {}", e.getMessage());
        }
    }

    private static boolean roomQuestionsHasColumn(List<String> cols, String name) {
        return cols.stream().anyMatch(c -> c.equalsIgnoreCase(name));
    }

    private void addRoomQuestionsColumnIfMissing(JdbcTemplate jdbc, List<String> cols, String column, String ddl) {
        if (roomQuestionsHasColumn(cols, column)) {
            return;
        }
        jdbc.execute("ALTER TABLE room_questions ADD COLUMN `" + column + "` " + ddl);
        cols.add(column);
        log.info("MySQL: added room_questions.{}", column);
    }

    /**
     * Legacy {@code quiz_attempts} rows sometimes predate normalized XP / mode columns.
     * Missing columns cause INSERT failures on POST /quizzsection/submit → app shows "could not sync".
     */
    private void alignQuizAttemptsTableColumns(JdbcTemplate jdbc) {
        try {
            List<String> cols = new ArrayList<>(jdbc.queryForList(
                    "SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'quiz_attempts'",
                    String.class));
            if (cols.isEmpty()) {
                return;
            }
            addQuizAttemptsColumnIfMissing(jdbc, cols, "normalized_xp_earned", "BIGINT NOT NULL DEFAULT 0");
            addQuizAttemptsColumnIfMissing(jdbc, cols, "seconds_per_question", "INT NOT NULL DEFAULT 30");
            addQuizAttemptsColumnIfMissing(jdbc, cols, "quiz_mode", "VARCHAR(32) NOT NULL DEFAULT 'SOLO'");
            ensureQuizAttemptsCategoryIsText(jdbc, cols);
        } catch (Exception e) {
            log.warn("MySQL: quiz_attempts alignment skipped: {}", e.getMessage());
        }
    }

    /**
     * Legacy VARCHAR(64/255) on {@code category} causes "Data too long" on INSERT →
     * {@link org.springframework.dao.DataIntegrityViolationException} → HTTP 409 on submit.
     */
    private void ensureQuizAttemptsCategoryIsText(JdbcTemplate jdbc, List<String> cols) {
        if (!quizAttemptsHasColumn(cols, "category")) {
            return;
        }
        try {
            jdbc.execute("ALTER TABLE quiz_attempts MODIFY COLUMN `category` TEXT NULL");
            log.info("MySQL: ensured quiz_attempts.category is TEXT");
        } catch (Exception e) {
            log.debug("MySQL: quiz_attempts.category TEXT modify skipped: {}", e.getMessage());
        }
    }

    private static boolean quizAttemptsHasColumn(List<String> cols, String name) {
        return cols.stream().anyMatch(c -> c.equalsIgnoreCase(name));
    }

    private void addQuizAttemptsColumnIfMissing(JdbcTemplate jdbc, List<String> cols, String column, String ddl) {
        if (quizAttemptsHasColumn(cols, column)) {
            return;
        }
        jdbc.execute("ALTER TABLE quiz_attempts ADD COLUMN `" + column + "` " + ddl);
        cols.add(column);
        log.info("MySQL: added quiz_attempts.{}", column);
    }

    /**
     * Railway / legacy DBs sometimes have a minimal {@code users} table (id, email, firebase_uid, …)
     * while JPA {@link com.example.quizz_appp.entity.User} expects stats + onboarding columns.
     * Hibernate {@code ddl-auto=update} may not run or may miss columns — add any that are absent.
     */
    private void alignUsersTableColumns(JdbcTemplate jdbc) {
        try {
            List<String> cols = new ArrayList<>(jdbc.queryForList(
                    "SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'users'",
                    String.class));
            if (cols.isEmpty()) {
                return;
            }
            addUsersColumnIfMissing(jdbc, cols, "public_user_id", "VARCHAR(255) NULL");
            addUsersColumnIfMissing(jdbc, cols, "points", "BIGINT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "total_normalized_xp", "BIGINT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "quiz_attempts_count", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "multiplayer_matches_played", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "total_correct_answers", "BIGINT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "total_questions_answered", "BIGINT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "current_streak_days", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "best_streak_days", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "last_quiz_activity_date", "DATE NULL");
            addUsersColumnIfMissing(jdbc, cols, "total_wins", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "total_losses", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "total_games_played", "INT NOT NULL DEFAULT 0");
            addUsersColumnIfMissing(jdbc, cols, "fcm_registration_token", "VARCHAR(512) NULL");
            addUsersColumnIfMissing(jdbc, cols, "onboarding_complete", "TINYINT(1) NULL");
            addUsersColumnIfMissing(jdbc, cols, "preferred_language_tag", "VARCHAR(16) NULL");
            ensureUsersPublicUserIdUniqueIndex(jdbc);
        } catch (Exception e) {
            log.warn("MySQL: users table alignment skipped: {}", e.getMessage());
        }
    }

    private static boolean usersHasColumn(List<String> cols, String name) {
        return cols.stream().anyMatch(c -> c.equalsIgnoreCase(name));
    }

    private void addUsersColumnIfMissing(JdbcTemplate jdbc, List<String> cols, String column, String ddl) {
        if (usersHasColumn(cols, column)) {
            return;
        }
        jdbc.execute("ALTER TABLE users ADD COLUMN `" + column + "` " + ddl);
        cols.add(column);
        log.info("MySQL: added users.{}", column);
    }

    private void ensureUsersPublicUserIdUniqueIndex(JdbcTemplate jdbc) {
        try {
            Integer n = jdbc.queryForObject(
                    "SELECT COUNT(1) FROM information_schema.STATISTICS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' "
                            + "AND INDEX_NAME = 'uk_users_public_user_id'",
                    Integer.class);
            if (n != null && n > 0) {
                return;
            }
            jdbc.execute("CREATE UNIQUE INDEX uk_users_public_user_id ON users (public_user_id)");
            log.info("MySQL: created unique index uk_users_public_user_id on users.public_user_id");
        } catch (Exception e) {
            log.debug("MySQL: uk_users_public_user_id index skipped: {}", e.getMessage());
        }
    }

    private void alignRoomPlayersUserIdColumn(JdbcTemplate jdbc) {
        try {
            List<String> cols = jdbc.queryForList(
                    "SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'room_players'",
                    String.class);
            if (cols.isEmpty()) {
                return;
            }
            boolean hasSnake = cols.stream().anyMatch("user_id"::equalsIgnoreCase);
            if (hasSnake) {
                return;
            }
            String legacy = cols.stream()
                    .filter(c -> c.equalsIgnoreCase("userId") || c.equalsIgnoreCase("userid"))
                    .findFirst()
                    .orElse(null);
            if (legacy == null) {
                return;
            }
            jdbc.execute("ALTER TABLE room_players CHANGE COLUMN `" + legacy + "` user_id VARCHAR(128) NOT NULL");
            log.info("MySQL: renamed room_players.{} -> user_id", legacy);
        } catch (Exception e) {
            log.warn("MySQL: room_players user_id alignment skipped: {}", e.getMessage());
        }
    }
}
