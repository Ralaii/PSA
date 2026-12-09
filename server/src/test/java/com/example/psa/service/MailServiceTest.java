package com.example.psa.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MailServiceTest {
    @SuppressWarnings("unchecked")
    private final ObjectProvider<JavaMailSender> noSmtp = mock(ObjectProvider.class);

    private MailService mailjet(String key, String secret, String from, RestClient.Builder b) {
        return new MailService(noSmtp, "mailjet", "", from, "PSA", "", key, secret, b);
    }

    private MailService brevo(String key, String from, RestClient.Builder b) {
        return new MailService(noSmtp, "brevo", "", from, "PSA", key, "", "", b);
    }

    @Test
    void mailjet_sendsTheMessageOverHttps() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        String basic = Base64.getEncoder().encodeToString("pub:sec".getBytes(StandardCharsets.UTF_8));
        server.expect(requestTo(MailService.MAILJET_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Basic " + basic))
                .andExpect(jsonPath("$.Messages[0].From.Email").value("psa@example.test"))
                .andExpect(jsonPath("$.Messages[0].From.Name").value("PSA"))
                .andExpect(jsonPath("$.Messages[0].To[0].Email").value("you@example.test"))
                .andExpect(jsonPath("$.Messages[0].Subject").value("Hello"))
                .andExpect(jsonPath("$.Messages[0].TextPart").value("Body"))
                .andRespond(withSuccess("{\"Messages\":[{\"Status\":\"success\"}]}", MediaType.APPLICATION_JSON));

        MailService mail = mailjet("pub", "sec", "psa@example.test", builder);

        assertThat(mail.isEnabled()).isTrue();
        assertThat(mail.send("you@example.test", "Hello", "Body")).isTrue();
        server.verify();
    }

    @Test
    void mailjet_errorIsReportedAsNotSent_notThrown() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(MailService.MAILJET_URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThat(mailjet("pub", "wrong", "psa@example.test", builder).send("you@example.test", "Hello", "Body"))
                .isFalse();
    }

    @Test
    void mailjet_needsBothKeysAndASender() {
        assertThat(mailjet("pub", "", "psa@example.test", RestClient.builder()).isEnabled()).isFalse();
        assertThat(mailjet("pub", "sec", "", RestClient.builder()).isEnabled()).isFalse();
    }

    @Test
    void brevo_sendsTheMessageOverHttps() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(MailService.BREVO_URL))
                .andExpect(header("api-key", "key-123"))
                .andExpect(jsonPath("$.sender.email").value("psa@example.test"))
                .andExpect(jsonPath("$.to[0].email").value("you@example.test"))
                .andRespond(withSuccess("{\"messageId\":\"<x>\"}", MediaType.APPLICATION_JSON));

        assertThat(brevo("key-123", "psa@example.test", builder).send("you@example.test", "Hello", "Body")).isTrue();
        server.verify();
    }

    @Test
    void smtpChosen_ignoresApiKeys() {
        MailService mail = new MailService(noSmtp, "smtp", "", "psa@example.test", "PSA",
                "key-123", "pub", "sec", RestClient.builder());
        assertThat(mail.isEnabled()).isFalse();   // SMTP chosen but no MAIL_HOST
    }

    @Test
    void unknownProvider_fallsBackToSmtp() {
        MailService mail = new MailService(noSmtp, "sendgrid", "", "psa@example.test", "PSA",
                "", "pub", "sec", RestClient.builder());
        assertThat(mail.isEnabled()).isFalse();
    }
}
