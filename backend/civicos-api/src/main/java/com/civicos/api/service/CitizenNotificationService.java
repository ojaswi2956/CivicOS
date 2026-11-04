package com.civicos.api.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.civicos.api.dto.CitizenNotificationListResponse;
import com.civicos.api.dto.CitizenNotificationResponse;
import com.civicos.api.entity.CitizenNotification;
import com.civicos.api.entity.Issue;
import com.civicos.api.entity.Role;
import com.civicos.api.entity.User;
import com.civicos.api.exception.ForbiddenException;
import com.civicos.api.exception.ResourceNotFoundException;
import com.civicos.api.repository.CitizenNotificationRepository;
import com.civicos.api.repository.UserRepository;

@Service
public class CitizenNotificationService {

    private final CitizenNotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public CitizenNotificationService(
            CitizenNotificationRepository notificationRepository,
            UserRepository userRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void notifyReporter(Issue issue, String type, String status) {
        User reporter = issue.getReportedBy();
        if (reporter == null || reporter.getRole() != Role.CITIZEN) {
            return;
        }

        CitizenNotification notification = new CitizenNotification();
        notification.setRecipient(reporter);
        notification.setIssueId(issue.getId());
        notification.setIssueTitle(issue.getTitle());
        notification.setType(type);
        notification.setStatus(status);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public CitizenNotificationListResponse getMyNotifications() {
        User recipient = getCurrentUser();
        List<CitizenNotificationResponse> notifications =
                notificationRepository
                        .findTop30ByRecipientOrderByCreatedAtDesc(recipient)
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return new CitizenNotificationListResponse(
                notifications,
                notificationRepository.countByRecipientAndReadAtIsNull(recipient)
        );
    }

    @Transactional
    public void markRead(Long notificationId) {
        User recipient = getCurrentUser();
        CitizenNotification notification =
                notificationRepository.findByIdAndRecipient(
                                notificationId,
                                recipient
                        )
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Notification not found"
                        ));

        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(getCurrentUser());
    }

    private User getCurrentUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ForbiddenException("User is not authenticated");
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Authenticated user not found"
                ));
    }

    private CitizenNotificationResponse toResponse(
            CitizenNotification notification
    ) {
        return new CitizenNotificationResponse(
                notification.getId(),
                notification.getIssueId(),
                notification.getIssueTitle(),
                notification.getType(),
                notification.getStatus(),
                notification.getCreatedAt().toString(),
                notification.getReadAt() == null
                        ? null
                        : notification.getReadAt().toString()
        );
    }
}
