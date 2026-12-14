package com.civicos.api.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@ConditionalOnProperty(
        name = "civicos.mail.provider",
        havingValue = "brevo"
)
public class BrevoVerificationEmailSender implements VerificationEmailSender {

    private final RestClient restClient;
    private final String fromEmail;
    private final String fromName;

    public BrevoVerificationEmailSender(
            RestClient.Builder restClientBuilder,
            @Value("${civicos.mail.brevo.api-key:}") String apiKey,
            @Value("${civicos.mail.from}") String fromEmail,
            @Value("${civicos.mail.from-name:CivicOS}") String fromName
    ) {
        Assert.hasText(apiKey, "BREVO_API_KEY must be configured when using Brevo");
        this.restClient = restClientBuilder
                .baseUrl("https://api.brevo.com")
                .defaultHeader("api-key", apiKey)
                .build();
        this.fromEmail = fromEmail;
        this.fromName = fromName;
    }

    @Override
    public void send(
            String recipientEmail,
            String subject,
            String text
    ) {
        Map<String, Object> request = Map.of(
                "sender", Map.of("name", fromName, "email", fromEmail),
                "to", List.of(Map.of("email", recipientEmail)),
                "subject", subject,
                "textContent", text
        );

        try {
            restClient.post()
                    .uri("/v3/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new MailSendException(
                    "Brevo email delivery failed",
                    exception
            );
        }
    }
}
