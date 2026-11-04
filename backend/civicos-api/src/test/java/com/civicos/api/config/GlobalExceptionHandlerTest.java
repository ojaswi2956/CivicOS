package com.civicos.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler =
            new GlobalExceptionHandler();

    @Test
    void mailDeliveryFailureReturnsActionableServiceUnavailableResponse() {
        var response = exceptionHandler.handleMailException(
                new MailSendException("SMTP connection refused")
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(
                "We couldn't send your verification email. Please try again later.",
                response.getBody().get("message")
        );
    }
}
