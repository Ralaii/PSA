package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.password.ForgotPasswordResponse;
import com.example.psa.dto.response.password.PasswordResetPreview;
import com.example.psa.entity.PasswordReset;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.PasswordResetRepository;
import com.example.psa.repository.SessionRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.security.LoginAttemptService;
import com.example.psa.security.Tokens;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Forgot password: the person enters their email, and if an active account has it, a one-time
 * link is emailed. The answer is the same whether or not an account matched, so the form can't be
 * used to find out who has an account. Setting a new password signs the account out everywhere.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {
    /** At most one email per account in this window. */
    static final Duration RESEND_GAP = Duration.ofMinutes(2);
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(ZoneId.of("Asia/Manila"));

    private final PasswordResetRepository resetRepository;
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttempts;
    private final MailService mailService;
    private final AuditService auditService;

    @Value("${app.password-reset.expiry-minutes:30}")
    private long expiryMinutes = 30;

    @Value("${app.base-url:http://localhost:5173}")
    private String baseUrl = "http://localhost:5173";

    @Transactional
    public ForgotPasswordResponse request(String rawEmail) {
        boolean mail = mailService.isEnabled();
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now();

        // emails aren't unique on people; only send when exactly one active account has it, and only
        // to a confirmed address (a mistyped email must not receive someone's reset link)
        List<User> matches = userRepository.findAllByEmail(email).stream()
                .filter(u -> u.getStatus() == AccountStatus.ACTIVE && u.isEmailVerified())
                .toList();
        if (matches.size() != 1) {
            if (matches.size() > 1) log.warn("Password reset skipped: {} active accounts share one email", matches.size());
            return new ForgotPasswordResponse(mail);
        }
        User user = matches.getFirst();
        if (!mail) {
            log.warn("Password reset requested for user {} but email isn't set up (MAIL_HOST)", user.getId());
            return new ForgotPasswordResponse(false);
        }
        if (resetRepository.existsByUserIdAndCreatedAtAfter(user.getId(), now.minus(RESEND_GAP))) {
            return new ForgotPasswordResponse(true);   // one was just sent
        }

        resetRepository.deleteExpiredBefore(now.minus(Duration.ofDays(1)));
        resetRepository.closeOpenForUser(user.getId(), now);

        String token = Tokens.newToken();
        PasswordReset r = new PasswordReset();
        r.setUser(user);
        r.setTokenHash(Tokens.hash(token));
        r.setCreatedAt(now);
        r.setExpiresAt(now.plus(Duration.ofMinutes(expiryMinutes)));
        resetRepository.save(r);

        String link = trimSlash(baseUrl) + "/reset-password/" + token;
        String body = resetEmail(user.getUsername(), link, r.getExpiresAt());
        // sent after commit, off the request thread: the answer takes as long with or without an account
        AfterCommit.run(() -> mailService.send(email, "Reset your PSA password", body));
        return new ForgotPasswordResponse(true);
    }

    @Transactional(readOnly = true)
    public PasswordResetPreview preview(String token) {
        PasswordReset r = resetRepository.findByTokenHash(Tokens.hash(token))
                .filter(x -> x.isOpen(Instant.now()) && x.getUser().getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(PasswordResetService::notFound);
        return new PasswordResetPreview(r.getUser().getUsername(), r.getExpiresAt());
    }

    @Transactional
    public void reset(String token, String newPassword) {
        Instant now = Instant.now();
        PasswordReset r = resetRepository.lockByTokenHash(Tokens.hash(token))
                .filter(x -> x.isOpen(now))
                .orElseThrow(PasswordResetService::notFound);
        User user = r.getUser();
        if (user.getStatus() != AccountStatus.ACTIVE) throw notFound();

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        resetRepository.closeOpenForUser(user.getId(), now);
        sessionRepository.revokeAllForUser(user.getId(), now);   // sign out everywhere
        loginAttempts.reset(user.getUsername());

        auditService.log(user.getId(), new AuditEntry(AuditAction.UPDATE, "ACCOUNT", user.getId(),
                Map.of("password", "reset by email link")));

        String email = user.getPeople() == null ? null : user.getPeople().getEmail();
        if (email != null) {
            String body = changedEmail(user.getUsername());
            AfterCommit.run(() -> mailService.send(email, "Your PSA password was changed", body));
        }
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("This reset link is invalid, already used, or has expired. Ask for a new one.");
    }

    private static String trimSlash(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private static String resetEmail(String username, String link, Instant expiresAt) {
        return """
                Hello,

                Someone asked to reset the password for the PSA account "%s".

                Open this link to choose a new password:
                %s

                The link works once and expires at %s (Philippine time).
                If you didn't ask for this, ignore this email: your password stays the same.
                """.formatted(username, link, TIME_FORMAT.format(expiresAt));
    }

    private static String changedEmail(String username) {
        return """
                Hello,

                The password for the PSA account "%s" was just changed, and the account was signed out
                on every device.

                If this wasn't you, contact your administrator right away.
                """.formatted(username);
    }
}
