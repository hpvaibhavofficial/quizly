package com.example.quizz_appp.service;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Sends device push via Firebase Cloud Messaging (FCM). Same delivery channel as
 * Firebase Console → Engage → Cloud Messaging; requires Firebase Admin credentials.
 * No-op when Firebase is not initialized.
 */
@Service
public class FcmPushService {

    private static final Logger log = LoggerFactory.getLogger(FcmPushService.class);

    public void sendToDeviceIfPossible(String registrationToken, String title, String body, String messageType) {
        if (registrationToken == null || registrationToken.isBlank()) {
            return;
        }
        if (FirebaseApp.getApps().isEmpty()) {
            log.debug("Firebase not initialized; skipping FCM send");
            return;
        }
        try {
            String type = (messageType != null && !messageType.isBlank()) ? messageType : "GENERAL";
            Message message = Message.builder()
                    .setToken(registrationToken.trim())
                    .setNotification(Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build())
                    .putData("type", type)
                    .build();
            FirebaseMessaging.getInstance().send(message);
        } catch (FirebaseMessagingException e) {
            log.warn("FCM send failed: {}", e.getMessage());
        }
    }
}
