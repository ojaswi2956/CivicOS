package com.civicos.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.civicos.api.dto.LoginRequest;
import com.civicos.api.dto.RegisterRequest;
import com.civicos.api.entity.Role;
import com.civicos.api.entity.User;
import com.civicos.api.exception.BadRequestException;
import com.civicos.api.repository.UserRepository;

import static org.mockito.Mockito.mock;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private VerificationEmailSender verificationEmailSender;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        verificationEmailSender = mock(VerificationEmailSender.class);
        authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                verificationEmailSender,
                "http://localhost:5173"
        );
    }

    @Test
    void registerSendsVerificationLinkAndStoresOnlyTokenHash() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Resident");
        request.setEmail(" Resident@Example.com ");
        request.setPassword("password123");

        when(userRepository.existsByEmailIgnoreCase("resident@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(request);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(savedUser.capture());
        assertEquals("resident@example.com", savedUser.getValue().getEmail());
        assertFalse(savedUser.getValue().isEmailVerified());
        assertEquals(64, savedUser.getValue().getEmailVerificationTokenHash().length());
        assertTrue(
                savedUser.getValue().getEmailVerificationTokenExpiresAt()
                        .isAfter(LocalDateTime.now())
        );

        ArgumentCaptor<String> recipient = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(verificationEmailSender).send(
                recipient.capture(),
                eq("Verify your CivicOS email address"),
                body.capture()
        );
        assertEquals("resident@example.com", recipient.getValue());
        assertTrue(body.getValue().contains("verifyEmail="));
        assertFalse(body.getValue().contains(
                savedUser.getValue().getEmailVerificationTokenHash()
        ));
    }

    @Test
    void loginRejectsUnverifiedEmail() {
        User user = new User();
        user.setEmail("resident@example.com");
        user.setPassword("encoded-password");
        user.setRole(Role.CITIZEN);
        user.setEmailVerified(false);

        LoginRequest request = new LoginRequest();
        request.setEmail("resident@example.com");
        request.setPassword("password123");

        when(userRepository.findByEmailIgnoreCase("resident@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded-password"))
                .thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.login(request));
        verify(jwtService, never()).generateToken(anyString());
    }

    @Test
    void verificationRequiresValidUnexpiredToken() {
        when(userRepository.verifyEmailByTokenHash(anyString(), any(LocalDateTime.class)))
                .thenReturn(0);

        assertThrows(
                BadRequestException.class,
                () -> authService.verifyEmail("invalid-token")
        );
        verify(userRepository).verifyEmailByTokenHash(
                anyString(),
                any(LocalDateTime.class)
        );
    }

    @Test
    void verificationConsumesTokenOnce() {
        when(userRepository.verifyEmailByTokenHash(anyString(), any(LocalDateTime.class)))
                .thenReturn(1);

        authService.verifyEmail("valid-token");

        verify(userRepository).verifyEmailByTokenHash(
                anyString(),
                any(LocalDateTime.class)
        );
    }
}
