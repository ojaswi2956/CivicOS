package com.civicos.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.civicos.api.dto.CitizenNotificationListResponse;
import com.civicos.api.service.CitizenNotificationService;

@RestController
@RequestMapping("/api/notifications")
public class CitizenNotificationController {

    private final CitizenNotificationService notificationService;

    public CitizenNotificationController(
            CitizenNotificationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @GetMapping("/my")
    public ResponseEntity<CitizenNotificationListResponse> getMyNotifications() {
        return ResponseEntity.ok(notificationService.getMyNotifications());
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead();
        return ResponseEntity.noContent().build();
    }
}
