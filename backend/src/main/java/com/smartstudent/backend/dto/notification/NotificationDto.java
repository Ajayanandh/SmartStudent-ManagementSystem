package com.smartstudent.backend.dto.notification;

import com.smartstudent.backend.entity.NotificationType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class NotificationDto {
    private final Long id;
    private final Long recipientUserId;
    private final String targetRole;
    private final String title;
    private final String message;
    private final NotificationType notificationType;
    private final boolean read;
    private final Instant readAt;
    private final Instant createdAt;
}
