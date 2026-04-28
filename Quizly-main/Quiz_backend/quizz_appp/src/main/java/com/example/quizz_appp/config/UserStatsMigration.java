package com.example.quizz_appp.config;

import com.example.quizz_appp.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-time style: copy legacy {@code points} into {@code totalNormalizedXp} so existing users keep progress.
 */
@Component
public class UserStatsMigration {

    private static final Logger log = LoggerFactory.getLogger(UserStatsMigration.class);

    private final UserRepository userRepository;

    public UserStatsMigration(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostConstruct
    @Transactional
    public void migrateLegacyPointsToNormalizedXp() {
        try {
            int n = userRepository.copyLegacyPointsToNormalizedXpWhereUnset();
            if (n > 0) {
                log.info("Migrated legacy points -> totalNormalizedXp for {} users", n);
            }
        } catch (Exception e) {
            log.warn("User stats migration skipped or failed: {}", e.getMessage());
        }
    }
}
