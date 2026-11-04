package com.civicos.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.civicos.api.entity.CitizenNotification;
import com.civicos.api.entity.User;

public interface CitizenNotificationRepository
        extends JpaRepository<CitizenNotification, Long> {

    List<CitizenNotification> findTop30ByRecipientOrderByCreatedAtDesc(User recipient);

    long countByRecipientAndReadAtIsNull(User recipient);

    Optional<CitizenNotification> findByIdAndRecipient(
            Long id,
            User recipient
    );

    @Modifying
    @Query("""
            update CitizenNotification notification
            set notification.readAt = CURRENT_TIMESTAMP
            where notification.recipient = :recipient
                and notification.readAt is null
            """)
    int markAllRead(@Param("recipient") User recipient);
}
