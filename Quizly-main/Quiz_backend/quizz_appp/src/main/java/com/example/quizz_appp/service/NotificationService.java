package com.example.quizz_appp.service;

import com.example.quizz_appp.dto.InAppNotificationDto;
import com.example.quizz_appp.dto.NotificationsResponse;
import com.example.quizz_appp.entity.InAppNotification;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.repository.InAppNotificationRepository;
import com.example.quizz_appp.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private final UserRepository userRepository;
    private final InAppNotificationRepository notificationRepository;
    private final FcmPushService fcmPushService;

    public NotificationService(
            UserRepository userRepository,
            InAppNotificationRepository notificationRepository,
            FcmPushService fcmPushService) {
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.fcmPushService = fcmPushService;
    }

    private User loadMutableUser(User principal) {
        if (principal.getId() != null) {
            return userRepository.findById(principal.getId())
                    .orElseThrow(() -> new IllegalStateException("No user row for id=" + principal.getId()));
        }
        return userRepository.findByFirebaseUid(principal.getFirebaseUid())
                .orElseThrow(() -> new IllegalStateException("No user row for firebaseUid=" + principal.getFirebaseUid()));
    }

    public void registerFcmToken(User principal, String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("token is required");
        }
        User entity = loadMutableUser(principal);
        entity.setFcmRegistrationToken(token.trim());
        userRepository.save(entity);
    }

    public NotificationsResponse listForUser(User principal, int limit) {
        User entity = loadMutableUser(principal);
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        List<InAppNotification> rows = notificationRepository.findByUserOrderByCreatedAtDesc(
                entity, PageRequest.of(0, safeLimit));
        long unread = notificationRepository.countByUserAndReadAtIsNull(entity);
        List<InAppNotificationDto> items = rows.stream()
                .map(n -> new InAppNotificationDto(
                        n.getId(),
                        n.getTitle(),
                        n.getBody(),
                        n.getMessageType(),
                        n.getCreatedAt(),
                        n.getReadAt()))
                .toList();
        return new NotificationsResponse(items, unread);
    }

    @Transactional
    public int markRead(User principal, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        User entity = loadMutableUser(principal);
        return notificationRepository.markReadForUser(entity, ids, Instant.now());
    }

    /**
     * Persist an in-app message and optionally send the same text as a push notification.
     * Call from other services (e.g. daily challenge, multiplayer) when you add those hooks.
     */
    @Transactional
    public InAppNotification createInAppAndOptionalPush(User user, String title, String body, String messageType, boolean sendPush) {
        InAppNotification row = new InAppNotification(user, title, body, messageType);
        notificationRepository.save(row);
        if (sendPush) {
            fcmPushService.sendToDeviceIfPossible(user.getFcmRegistrationToken(), title, body, messageType);
        }
        return row;
    }
}
