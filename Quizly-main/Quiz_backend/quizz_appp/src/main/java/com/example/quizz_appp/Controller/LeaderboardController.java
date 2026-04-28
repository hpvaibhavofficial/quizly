package com.example.quizz_appp.Controller;

import com.example.quizz_appp.dto.LeaderboardEntryDTO;
import com.example.quizz_appp.dto.LeaderboardResponse;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.repository.UserRepository;
import com.example.quizz_appp.service.LevelCurve;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/leaderboard")
public class LeaderboardController {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardController.class);

    private final UserRepository userRepository;

    public LeaderboardController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Top 200 by normalized XP (fair solo/custom/1v1). Tie-break: lower user id first (earlier account).
     */
    @GetMapping
    public ResponseEntity<LeaderboardResponse> getLeaderboard(
            Authentication authentication,
            @RequestParam(required = false) String userId
    ) {
        if (userId == null || userId.isBlank()) {
            if (authentication != null && authentication.getPrincipal() instanceof User) {
                userId = ((User) authentication.getPrincipal()).getFirebaseUid();
            }
        }
        log.info("Fetching leaderboard, userId: {}", userId);

        List<User> topUsers = userRepository.findTop200ByActiveTrueOrderByTotalNormalizedXpDescIdAsc();

        List<LeaderboardEntryDTO> topPlayers = new ArrayList<>();
        int rank = 1;
        for (User user : topUsers) {
            topPlayers.add(toEntry(rank++, user));
        }

        LeaderboardEntryDTO currentUserEntry = null;
        int currentUserRank = 0;

        if (userId != null && !userId.isEmpty()) {
            Optional<User> currentUserOpt = userRepository.findByFirebaseUid(userId);
            if (currentUserOpt.isPresent()) {
                User currentUser = currentUserOpt.get();
                currentUserRank = userRepository.getUserLeaderboardRank(
                        currentUser.getTotalNormalizedXp(),
                        currentUser.getId()
                );
                currentUserEntry = toEntry(currentUserRank, currentUser);
            }
        }

        LeaderboardResponse response = new LeaderboardResponse(topPlayers, currentUserEntry, currentUserRank);
        log.info("Returning {} leaderboard entries, current user rank: {}", topPlayers.size(), currentUserRank);

        return ResponseEntity.ok(response);
    }

    private static LeaderboardEntryDTO toEntry(int rank, User user) {
        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isEmpty()) {
            displayName = "Player";
        }
        String publicUserId = user.getPublicUserId() != null ? user.getPublicUserId() : "—";

        double accuracy = 0.0;
        if (user.getTotalQuestionsAnswered() > 0) {
            accuracy = (user.getTotalCorrectAnswers() * 100.0) / user.getTotalQuestionsAnswered();
        }

        long totalXp = user.getTotalNormalizedXp();
        int level = LevelCurve.calculateLevel(totalXp);
        long xpInto = LevelCurve.xpIntoCurrentLevel(totalXp);
        long xpSpan = Math.max(1L, LevelCurve.xpRequiredForLevelSpan(level));

        return new LeaderboardEntryDTO(
                rank,
                displayName,
                publicUserId,
                user.getTotalWins(),
                totalXp,
                Math.round(accuracy * 10.0) / 10.0,
                user.getQuizAttemptsCount(),
                user.getMultiplayerMatchesPlayed(),
                level,
                user.getTotalQuestionsAnswered(),
                user.getPoints(),
                xpInto,
                xpSpan,
                user.getCurrentStreakDays()
        );
    }
}
