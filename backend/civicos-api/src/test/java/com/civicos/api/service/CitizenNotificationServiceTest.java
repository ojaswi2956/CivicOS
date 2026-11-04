package com.civicos.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.civicos.api.entity.CitizenNotification;
import com.civicos.api.entity.Role;
import com.civicos.api.entity.User;
import com.civicos.api.repository.CitizenNotificationRepository;
import com.civicos.api.repository.UserRepository;

class CitizenNotificationServiceTest {

    private CitizenNotificationRepository notificationRepository;
    private UserRepository userRepository;
    private CitizenNotificationService notificationService;
    private User citizen;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(CitizenNotificationRepository.class);
        userRepository = mock(UserRepository.class);
        notificationService = new CitizenNotificationService(
                notificationRepository,
                userRepository
        );

        citizen = new User();
        citizen.setId(8L);
        citizen.setEmail("citizen@example.com");
        citizen.setRole(Role.CITIZEN);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        citizen.getEmail(),
                        "password",
                        List.of()
                )
        );
        when(userRepository.findByEmail(citizen.getEmail()))
                .thenReturn(Optional.of(citizen));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsOnlyAuthenticatedCitizensNotificationsAndUnreadCount() {
        when(notificationRepository.findTop30ByRecipientOrderByCreatedAtDesc(citizen))
                .thenReturn(List.of());
        when(notificationRepository.countByRecipientAndReadAtIsNull(citizen))
                .thenReturn(2L);

        var result = notificationService.getMyNotifications();

        assertEquals(2L, result.getUnreadCount());
        assertEquals(0, result.getItems().size());
        verify(notificationRepository)
                .findTop30ByRecipientOrderByCreatedAtDesc(citizen);
        verify(notificationRepository)
                .countByRecipientAndReadAtIsNull(citizen);
    }

    @Test
    void notificationCreatedForReporterIsScopedToThatCitizen() {
        var issue = mock(com.civicos.api.entity.Issue.class);
        var reporter = new User();
        reporter.setId(8L);
        reporter.setRole(Role.CITIZEN);
        when(issue.getReportedBy()).thenReturn(reporter);
        when(issue.getId()).thenReturn(42L);
        when(issue.getTitle()).thenReturn("Broken streetlight");

        notificationService.notifyReporter(issue, "STATUS_UPDATED", "VERIFIED");

        var notification = org.mockito.ArgumentCaptor.forClass(
                CitizenNotification.class
        );
        verify(notificationRepository).save(notification.capture());
        assertEquals(reporter, notification.getValue().getRecipient());
        assertEquals(42L, notification.getValue().getIssueId());
        assertEquals("STATUS_UPDATED", notification.getValue().getType());
        assertEquals("VERIFIED", notification.getValue().getStatus());
    }
}
