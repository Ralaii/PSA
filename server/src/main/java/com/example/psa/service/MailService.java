package com.example.psa.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sends plain-text email through the provider chosen by MAIL_PROVIDER:
 * <ul>
 *   <li><b>smtp</b> (default; local and self-hosted on the client's network): MAIL_HOST etc.,
 *       e.g. Gmail with an App Password.</li>
 *   <li><b>mailjet</b> (default in the prod profile, the hosted demo): Mailjet's HTTPS API, because
 *       Render's free plan blocks mail ports. Needs MAILJET_API_KEY and MAILJET_SECRET_KEY, and
 *       MAIL_FROM must be a sender activated in Mailjet.</li>
 *   <li><b>brevo</b>: Brevo's HTTPS API. Needs BREVO_API_KEY and a sender verified in Brevo.</li>
 * </ul>
 * When the chosen provider isn't configured, nothing is sent and callers fall back to showing the link.
 */
@Slf4j
@Service
public class MailService {
    static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";
    static final String MAILJET_URL = "https://api.mailjet.com/v3.1/send";

    enum Provider { SMTP, MAILJET, BREVO }

    private final ObjectProvider<JavaMailSender> sender;
    private final Provider provider;
    private final String host;
    private final String from;
    private final String fromName;
    private final String brevoKey;
    private final String mailjetKey;
    private final String mailjetSecret;
    private final RestClient http;

    @Autowired
    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${app.mail.provider:smtp}") String provider,
                       @Value("${spring.mail.host:}") String host,
                       @Value("${app.mail.from:}") String from,
                       @Value("${app.mail.from-name:PSA}") String fromName,
                       @Value("${app.mail.brevo-api-key:}") String brevoKey,
                       @Value("${app.mail.mailjet-api-key:}") String mailjetKey,
                       @Value("${app.mail.mailjet-secret-key:}") String mailjetSecret) {
        this(sender, provider, host, from, fromName, brevoKey, mailjetKey, mailjetSecret,
                RestClient.builder().requestFactory(timeouts()));
    }

    /** Tests pass a RestClient.Builder bound to a mock server. */
    MailService(ObjectProvider<JavaMailSender> sender, String provider, String host, String from, String fromName,
                String brevoKey, String mailjetKey, String mailjetSecret, RestClient.Builder httpClient) {
        this.sender = sender;
        this.provider = parse(provider);
        this.host = trim(host);
        this.from = trim(from);
        this.fromName = trim(fromName).isEmpty() ? "PSA" : trim(fromName);
        this.brevoKey = trim(brevoKey);
        this.mailjetKey = trim(mailjetKey);
        this.mailjetSecret = trim(mailjetSecret);
        this.http = httpClient.build();

        switch (this.provider) {
            case SMTP -> log.info("Email provider: SMTP{}", this.host.isEmpty() ? " (not set up: MAIL_HOST is empty)" : " via " + this.host);
            case MAILJET -> log.info("Email provider: Mailjet API{}", isEnabled() ? ""
                    : " (not set up: needs MAILJET_API_KEY, MAILJET_SECRET_KEY and MAIL_FROM)");
            case BREVO -> log.info("Email provider: Brevo API{}", isEnabled() ? ""
                    : " (not set up: needs BREVO_API_KEY and MAIL_FROM)");
        }
    }

    public boolean isEnabled() {
        return switch (provider) {
            case SMTP -> !host.isEmpty() && sender.getIfAvailable() != null;
            case MAILJET -> !mailjetKey.isEmpty() && !mailjetSecret.isEmpty() && !from.isEmpty();
            case BREVO -> !brevoKey.isEmpty() && !from.isEmpty();
        };
    }

    /** @return true when the message was handed to the mail service; never throws for mail problems. */
    public boolean send(String to, String subject, String body) {
        if (!isEnabled()) return false;
        try {
            switch (provider) {
                case SMTP -> sendWithSmtp(to, subject, body);
                case MAILJET -> sendWithMailjet(to, subject, body);
                case BREVO -> sendWithBrevo(to, subject, body);
            }
            log.info("Sent email \"{}\" to {}", subject, to);
            return true;
        } catch (MailException | RestClientException e) {
            // Gmail "Username and Password not accepted" = MAIL_PASSWORD isn't an App Password.
            // Mailjet/Brevo 401 = wrong keys; 400/403 about the sender = MAIL_FROM isn't activated there.
            log.error("Could not send email \"{}\" to {}: {}", subject, to, e.getMessage());
            return false;
        } catch (RuntimeException e) {
            // some emails are sent on a background thread, where an uncaught error would vanish
            log.error("Could not send email \"{}\" to {}", subject, to, e);
            return false;
        }
    }

    private void sendWithSmtp(String to, String subject, String body) {
        SimpleMailMessage msg = new SimpleMailMessage();
        if (!from.isEmpty()) msg.setFrom(from);
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(body);
        sender.getObject().send(msg);
    }

    private void sendWithMailjet(String to, String subject, String body) {
        Map<String, Object> message = Map.of(
                "From", Map.of("Email", from, "Name", fromName),
                "To", List.of(Map.of("Email", to)),
                "Subject", subject,
                "TextPart", body);
        String basic = Base64.getEncoder()
                .encodeToString((mailjetKey + ":" + mailjetSecret).getBytes(StandardCharsets.UTF_8));
        http.post()
                .uri(MAILJET_URL)
                .header("Authorization", "Basic " + basic)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(Map.of("Messages", List.of(message)))
                .retrieve()
                .toBodilessEntity();   // 4xx/5xx throw RestClientResponseException
    }

    private void sendWithBrevo(String to, String subject, String body) {
        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", fromName, "email", from),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "textContent", body);
        http.post()
                .uri(BREVO_URL)
                .header("api-key", brevoKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    private static Provider parse(String value) {
        String v = trim(value).toUpperCase(Locale.ROOT);
        try {
            return v.isEmpty() ? Provider.SMTP : Provider.valueOf(v);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown MAIL_PROVIDER '{}'; use smtp, mailjet or brevo. Falling back to smtp.", value);
            return Provider.SMTP;
        }
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(10_000);
        f.setReadTimeout(15_000);
        return f;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
