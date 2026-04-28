package com.example.quizz_appp.dto;

import java.util.List;

public record NotificationsResponse(List<InAppNotificationDto> items, long unreadCount) {}
