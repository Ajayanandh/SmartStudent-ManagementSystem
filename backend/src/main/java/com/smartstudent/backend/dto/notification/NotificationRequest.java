package com.smartstudent.backend.dto.notification;

import com.smartstudent.backend.entity.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificationRequest {
    private Long recipientUserId;

    @Size(max = 30)
    private String targetRole;

    @NotBlank(message = "Title is required")
    @Size(max = 150)
    private String title;

    @NotBlank(message = "Message is required")
    @Size(max = 1000)
    private String message;

    private NotificationType notificationType;
}
