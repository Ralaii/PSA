package com.example.psa.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends plain-text email through SMTP (Gmail for the demo: smtp.gmail.com with an App Password).
 * Optional: with no MAIL_HOST set, nothing is sent and callers fall back to showing the link.
 */
@Slf4j
@Service
public class MailService {
    private final ObjectProvider<JavaMailSender> sender;
    private final String host;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${spring.mail.host:}") String host,
                       @Value("${app.mail.from:}") String from) {
        this.sender = sender;
        this.host = host == null ? "" : host.trim();
        this.from = from == null ? "" : from.trim();
    }

    public boolean isEnabled() {
        return !host.isEmpty() && sender.getIfAvailable() != null;
    }

    /** @return true when the message was handed to the mail server; never throws for mail problems. */
    public boolean send(String to, String subject, String body) {
        if (!isEnabled()) return false;
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            if (!from.isEmpty()) msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            sender.getObject().send(msg);
            log.info("Sent email \"{}\" to {}", subject, to);
            return true;
        } catch (MailException e) {
            // Gmail "Username and Password not accepted" = MAIL_PASSWORD isn't an App Password
            log.error("Could not send email \"{}\" to {}: {}", subject, to, e.getMessage());
            return false;
        } catch (RuntimeException e) {
            // some emails are sent on a background thread, where an uncaught error would vanish
            log.error("Could not send email \"{}\" to {}", subject, to, e);
            return false;
        }
    }
}
