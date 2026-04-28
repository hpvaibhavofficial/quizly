package com.example.quizz_appp.Controller;

import com.example.quizz_appp.dto.MeResponseDto;
import com.example.quizz_appp.dto.OnboardingCompleteRequest;
import com.example.quizz_appp.dto.UpdateProfileRequest;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
public class TestController {

    private static final Logger log = LoggerFactory.getLogger(TestController.class);

    private static final List<String> ALLOWED_LANGUAGE_TAGS = List.of("en", "hi", "mr", "bn", "kn", "ta");

    private final UserRepository userRepository;

    public TestController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Prefer DB id from the security principal — avoids rare firebaseUid lookup mismatches. */
    private User loadMutableUserFromPrincipal(User principal) {
        if (principal.getId() != null) {
            return userRepository.findById(principal.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "No user row for id=" + principal.getId() + " (firebaseUid=" + principal.getFirebaseUid() + ")"));
        }
        return userRepository.findByFirebaseUid(principal.getFirebaseUid())
                .orElseThrow(() -> new IllegalStateException(
                        "No user row for firebaseUid=" + principal.getFirebaseUid()));
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponseDto> me(Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        return ResponseEntity.ok(MeResponseDto.fromUser(user));
    }

    @PatchMapping("/me")
    public ResponseEntity<?> updateProfile(
            Authentication authentication,
            @RequestBody UpdateProfileRequest request) {
        User user = (User) authentication.getPrincipal();

        String displayName = request.getDisplayName();
        if (displayName != null) {
            displayName = displayName.trim();
        }
        if (displayName == null || displayName.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "message", "Display name is required"));
        }
        if (displayName.length() > 50) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "message", "Display name must be at most 50 characters"));
        }

        try {
            User entity = loadMutableUserFromPrincipal(user);
            entity.setDisplayName(displayName);
            userRepository.save(entity);
            return ResponseEntity.ok(MeResponseDto.fromUser(entity));
        } catch (Exception e) {
            log.error("PATCH /me failed for firebaseUid={}: {}", user.getFirebaseUid(), e.getMessage(), e);
            throw e;
        }
    }

    @PatchMapping("/me/onboarding")
    public ResponseEntity<?> completeOnboarding(
            Authentication authentication,
            @RequestBody OnboardingCompleteRequest request) {
        User user = (User) authentication.getPrincipal();
        String raw = request.getLanguageTag();
        if (raw == null || raw.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "message", "languageTag is required"));
        }
        String tag = raw.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_LANGUAGE_TAGS.contains(tag)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "message", "Unsupported languageTag"));
        }

        try {
            User entity = loadMutableUserFromPrincipal(user);
            entity.setPreferredLanguageTag(tag);
            entity.setOnboardingComplete(true);
            userRepository.save(entity);
            return ResponseEntity.ok(MeResponseDto.fromUser(entity));
        } catch (Exception e) {
            log.error("PATCH /me/onboarding failed for firebaseUid={}: {}", user.getFirebaseUid(), e.getMessage(), e);
            throw e;
        }
    }
}
