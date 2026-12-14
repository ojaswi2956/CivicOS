package com.civicos.api.service;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BrevoVerificationEmailSenderTest {

    @Test
    void sendsVerificationEmailThroughBrevoApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-api-key"))
                .andExpect(content().json(
                        "{\"sender\":{\"name\":\"CivicOS\",\"email\":\"sender@example.com\"}," +
                                "\"to\":[{\"email\":\"resident@example.com\"}]," +
                                "\"subject\":\"Verify your CivicOS email address\"," +
                                "\"textContent\":\"Open the verification link.\"}"
                ))
                .andRespond(withStatus(HttpStatus.CREATED));

        BrevoVerificationEmailSender sender = new BrevoVerificationEmailSender(
                builder,
                "test-api-key",
                "sender@example.com",
                "CivicOS"
        );

        sender.send(
                "resident@example.com",
                "Verify your CivicOS email address",
                "Open the verification link."
        );

        server.verify();
    }
}
