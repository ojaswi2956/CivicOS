package com.civicos.api.service;

public interface VerificationEmailSender {

    void send(
            String recipientEmail,
            String subject,
            String text
    );
}
