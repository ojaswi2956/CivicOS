package com.civicos.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.civicos.api.dto.AssignIssueRequest;
import com.civicos.api.entity.Issue;
import com.civicos.api.entity.IssueCategory;
import com.civicos.api.entity.IssuePriority;
import com.civicos.api.entity.IssueStatus;
import com.civicos.api.entity.Role;
import com.civicos.api.entity.User;
import com.civicos.api.exception.BadRequestException;
import com.civicos.api.repository.IssueRepository;
import com.civicos.api.repository.IssueStatusHistoryRepository;
import com.civicos.api.repository.UserRepository;

class IssueAssignmentServiceTest {

    private IssueRepository issueRepository;
    private UserRepository userRepository;
    private IssueStatusHistoryRepository historyRepository;
    private CitizenNotificationService notificationService;
    private IssueService issueService;

    @BeforeEach
    void setUp() {
        issueRepository = mock(IssueRepository.class);
        userRepository = mock(UserRepository.class);
        historyRepository = mock(IssueStatusHistoryRepository.class);
        notificationService = mock(CitizenNotificationService.class);
        issueService = new IssueService(
                issueRepository,
                userRepository,
                historyRepository,
                mock(IssueStatusTransitionService.class),
                notificationService,
                "uploads/issues"
        );

        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@civicos.com");
        admin.setRole(Role.ADMIN);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        admin.getEmail(),
                        "password",
                        List.of()
                )
        );
        when(userRepository.findByEmail(admin.getEmail()))
                .thenReturn(Optional.of(admin));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void assignsVerifiedIssueAndMovesItToAssigned() {
        Issue issue = createIssue(IssueStatus.VERIFIED);
        User departmentOfficer = new User();
        departmentOfficer.setId(2L);
        departmentOfficer.setName("Department Officer");
        departmentOfficer.setRole(Role.DEPARTMENT);

        when(issueRepository.findById(10L)).thenReturn(Optional.of(issue));
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(departmentOfficer));
        when(issueRepository.save(issue)).thenReturn(issue);

        AssignIssueRequest request = new AssignIssueRequest();
        request.setAssignedTo(2L);

        var response = issueService.assignIssue(10L, request);

        assertEquals(IssueStatus.ASSIGNED.name(), response.getStatus());
        assertEquals(departmentOfficer, issue.getAssignedTo());
        verify(historyRepository).save(any());
        verify(notificationService).notifyReporter(
                issue,
                "ISSUE_ASSIGNED",
                IssueStatus.ASSIGNED.name()
        );
    }

    @Test
    void doesNotAssignReportedIssueBeforeVerification() {
        Issue issue = createIssue(IssueStatus.REPORTED);
        User departmentOfficer = new User();
        departmentOfficer.setId(2L);
        departmentOfficer.setRole(Role.DEPARTMENT);

        when(issueRepository.findById(10L)).thenReturn(Optional.of(issue));
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(departmentOfficer));

        AssignIssueRequest request = new AssignIssueRequest();
        request.setAssignedTo(2L);

        assertThrows(
                BadRequestException.class,
                () -> issueService.assignIssue(10L, request)
        );
        verify(issueRepository, org.mockito.Mockito.never()).save(issue);
    }

    private Issue createIssue(IssueStatus status) {
        User reporter = new User();
        reporter.setId(3L);
        reporter.setName("Citizen");

        Issue issue = new Issue();
        issue.setTitle("Drainage issue");
        issue.setDescription("Blocked drain");
        issue.setCategory(IssueCategory.DRAINAGE);
        issue.setPriority(IssuePriority.HIGH);
        issue.setStatus(status);
        issue.setLatitude(28.6);
        issue.setLongitude(77.2);
        issue.setReportedBy(reporter);
        issue.setCreatedAt(LocalDateTime.now());
        issue.setUpdatedAt(LocalDateTime.now());
        return issue;
    }

}
