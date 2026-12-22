package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.notification.NotificationDto;
import com.smartstudent.backend.dto.notification.NotificationRequest;
import com.smartstudent.backend.entity.AppUser;
import com.smartstudent.backend.entity.Notification;
import com.smartstudent.backend.entity.NotificationType;
import com.smartstudent.backend.exception.ForbiddenException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.repository.AppUserRepository;
import com.smartstudent.backend.repository.NotificationRepository;
import com.smartstudent.backend.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final AppUserRepository appUserRepository;

    @Transactional
    public NotificationDto create(NotificationRequest request, Long actorUserId) {
        AppUser recipient = null;
        if (request.getRecipientUserId() != null) {
            recipient = appUserRepository.findById(request.getRecipientUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Recipient user not found"));
        }
        AppUser creator = appUserRepository.findById(actorUserId).orElse(null);

        String targetRole = (request.getTargetRole() == null || request.getTargetRole().isBlank())
                ? null
                : request.getTargetRole().trim().toUpperCase();

        Notification notification = Notification.builder()
                .recipientUser(recipient)
                .targetRole(targetRole)
                .title(request.getTitle().trim())
                .message(request.getMessage().trim())
                .notificationType(request.getNotificationType() == null ? NotificationType.INFO : request.getNotificationType())
                .read(false)
                .createdByUser(creator)
                .build();

        return toDto(notificationRepository.save(notification));
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> listForUser(UserPrincipal principal) {
        return notificationRepository.findForUser(principal.getId(), principal.getRoleNames()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countUnread(UserPrincipal principal) {
        return notificationRepository.countUnreadForUser(principal.getId(), principal.getRoleNames());
    }

    @Transactional
    public NotificationDto markAsRead(Long id, UserPrincipal principal) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));

        boolean canAccess = (notification.getRecipientUser() != null && notification.getRecipientUser().getId().equals(principal.getId()))
                || (notification.getRecipientUser() == null && (notification.getTargetRole() == null
                || principal.getRoleNames().contains(notification.getTargetRole().toUpperCase())));

        if (!canAccess) {
            throw new ForbiddenException("Cannot access another user's notification");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return toDto(notification);
    }

    @Transactional
    public int markAllAsRead(UserPrincipal principal) {
        List<Notification> items = notificationRepository.findForUser(principal.getId(), principal.getRoleNames());
        Instant now = Instant.now();
        int updated = 0;
        for (Notification n : items) {
            if (!n.isRead()) {
                n.setRead(true);
                n.setReadAt(now);
                notificationRepository.save(n);
                updated++;
            }
        }
        return updated;
    }

    private NotificationDto toDto(Notification n) {
        return NotificationDto.builder()
                .id(n.getId())
                .recipientUserId(n.getRecipientUser() == null ? null : n.getRecipientUser().getId())
                .targetRole(n.getTargetRole())
                .title(n.getTitle())
                .message(n.getMessage())
                .notificationType(n.getNotificationType())
                .read(n.isRead())
                .readAt(n.getReadAt())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
