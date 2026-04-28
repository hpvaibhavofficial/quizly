package com.example.quizz_appp.dto;

import java.time.Instant;

public record InAppNotificationDto(
        long id,
        String title,
        String body,
        String messageType,
        Instant createdAt,
        Instant readAt
) {}
