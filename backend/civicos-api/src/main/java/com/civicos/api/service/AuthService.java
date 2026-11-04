package com.civicos.api.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import com.civicos.api.dto.AuthResponse;
import com.civicos.api.dto.LoginRequest;
import com.civicos.api.dto.RegisterRequest;
import com.civicos.api.entity.Role;
import com.civicos.api.entity.User;
import com.civicos.api.exception.BadRequestException;
import com.civicos.api.repository.UserRepository;

@Service
public class AuthService {

    private static final Duration VERIFICATION_TOKEN_LIFETIME = Duration.ofHours(24);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JavaMailSender mailSender;
    private final String mailFrom;
    private final String frontendUrl;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            JavaMailSender mailSender,
            @Value("${civicos.mail.from}") String mailFrom,
            @Value("${civicos.frontend.url}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("Email is already registered");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(email);

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        // Every public registration creates a CITIZEN.
        // ADMIN and DEPARTMENT users must be created separately.
        user.setRole(Role.CITIZEN);
        user.setCreatedAt(LocalDateTime.now());
        user.setEmailVerified(false);

        String rawToken = generateVerificationToken();
        user.setEmailVerificationTokenHash(hashToken(rawToken));
        user.setEmailVerificationTokenExpiresAt(
                LocalDateTime.now().plus(VERIFICATION_TOKEN_LIFETIME)
        );

        User savedUser = userRepository.saveAndFlush(user);
        sendVerificationEmail(savedUser, rawToken);

        return new AuthResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole().name()
        );
    }

    @Transactional
    public void verifyEmail(String token) {
        int verifiedUsers = userRepository.verifyEmailByTokenHash(
                hashToken(token),
                LocalDateTime.now()
        );
        if (verifiedUsers != 1) {
            throw new BadRequestException(
                    "This verification link is invalid or has expired"
            );
        }
    }

    public AuthResponse login(LoginRequest request) {

        User user = userRepository.findByEmailIgnoreCase(
                        request.getEmail().trim().toLowerCase(Locale.ROOT)
                )
                .orElseThrow(() ->
                        new BadRequestException(
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        )) {
            throw new BadRequestException(
                    "Invalid email or password"
            );
        }

        if (!user.isEmailVerified()) {
            throw new BadRequestException(
                    "Please verify your email address before signing in"
            );
        }

        String token =
                jwtService.generateToken(user.getEmail());

        return new AuthResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                token
        );
    }

    private void sendVerificationEmail(User user, String token) {
        String verificationUrl = UriComponentsBuilder
                .fromUriString(frontendUrl)
                .replaceQuery(null)
                .fragment(null)
                .queryParam("verifyEmail", token)
                .build()
                .toUriString();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(user.getEmail());
        message.setSubject("Verify your CivicOS email address");
        message.setText(
                "Hello " + user.getName() + ",\n\n" +
                        "Please verify your email address to activate your CivicOS account:\n" +
                        verificationUrl + "\n\n" +
                        "This link expires in 24 hours. If you did not create this account, " +
                        "you can ignore this email."
        );
        mailSender.send(message);
    }

    private static String generateVerificationToken() {
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    private static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}