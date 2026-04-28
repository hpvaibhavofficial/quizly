package com.example.quizz_appp.Controller;

import com.example.quizz_appp.dto.FcmTokenRequest;
import com.example.quizz_appp.dto.MarkNotificationsReadRequest;
import com.example.quizz_appp.dto.NotificationsResponse;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PatchMapping("/me/fcm-token")
    public ResponseEntity<?> registerFcmToken(Authentication authentication, @RequestBody FcmTokenRequest request) {
        User user = (User) authentication.getPrincipal();
        try {
            notificationService.registerFcmToken(user, request != null ? request.getToken() : null);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "message", e.getMessage()));
        }
    }

    @GetMapping("/me/notifications")
    public ResponseEntity<NotificationsResponse> listNotifications(
            Authentication authentication,
            @RequestParam(name = "limit", defaultValue = "50") int limit) {
        User user = (User) authentication.getPrincipal();
        return ResponseEntity.ok(notificationService.listForUser(user, limit));
    }

    @PatchMapping("/me/notifications/read")
    public ResponseEntity<?> markRead(Authentication authentication, @RequestBody MarkNotificationsReadRequest request) {
        User user = (User) authentication.getPrincipal();
        if (request == null || request.getIds() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "message", "ids is required"));
        }
        notificationService.markRead(user, request.getIds());
        return ResponseEntity.noContent().build();
    }
}
