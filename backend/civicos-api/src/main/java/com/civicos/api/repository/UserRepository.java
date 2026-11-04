package com.civicos.api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.civicos.api.entity.Role;
import com.civicos.api.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    @Modifying
    @Query("""
            update User u
            set u.emailVerified = true,
                u.emailVerificationTokenHash = null,
                u.emailVerificationTokenExpiresAt = null
            where u.emailVerificationTokenHash = :tokenHash
                and u.emailVerificationTokenExpiresAt > :now
            """)
    int verifyEmailByTokenHash(
            @Param("tokenHash") String tokenHash,
            @Param("now") LocalDateTime now
    );

    List<User> findAllByRoleOrderByNameAsc(Role role);
}