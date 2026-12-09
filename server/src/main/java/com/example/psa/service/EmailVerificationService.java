package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.email.EmailLinkResponse;
import com.example.psa.dto.response.email.EmailStatusResponse;
import com.example.psa.dto.response.email.EmailVerifiedResponse;
import com.example.psa.entity.EmailVerification;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.exception.BadRequestException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.EmailVerificationRepository;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.entity.People;
import com.example.psa.exception.DuplicateResourceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.LinkedHashMap;
import com.example.psa.security.Tokens;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * "Confirm your email": a one-time link proves the person owns the address on their account.
 * Sent on sign-up, and on request (signed in, or from the public resend form for sign-ups that
 * can't sign in yet). Password reset links only go to confirmed addresses.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {
    static final Duration RESEND_GAP = Duration.ofMinutes(2);
    /** Sign-ups awaiting approval can confirm too, so admins see it before approving. */
    private static final Set<AccountStatus> CAN_VERIFY = Set.of(AccountStatus.ACTIVE, AccountStatus.PENDING);

    private final EmailVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final PeopleRepository peopleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RedisCache redisCache;
    private final AuditService auditService;

    @Value("${app.email-verification.expiry-hours:24}")
    private long expiryHours = 24;

    @Value("${app.base-url:http://localhost:5173}")
    private String baseUrl = "http://localhost:5173";

    /** Emails a link to the account's current address. @return false when nothing was sent. */
    @Transactional
    public boolean sendFor(User user) {
        String email = user.getPeople() == null ? null : user.getPeople().getEmail();
        if (email == null || email.isBlank() || user.isEmailVerified() || !mailService.isEnabled()) return false;
        Instant now = Instant.now();
        if (verificationRepository.existsByUserIdAndCreatedAtAfter(user.getId(), now.minus(RESEND_GAP))) {
            return false;   // one was just sent
        }
        verificationRepository.deleteExpiredBefore(now.minus(Duration.ofDays(1)));
        verificationRepository.closeOpenForUser(user.getId(), now);

        String token = Tokens.newToken();
        EmailVerification v = new EmailVerification();
        v.setUser(user);
        v.setEmail(email.trim().toLowerCase(Locale.ROOT));
        v.setTokenHash(Tokens.hash(token));
        v.setCreatedAt(now);
        v.setExpiresAt(now.plus(Duration.ofHours(expiryHours)));
        verificationRepository.save(v);

        String link = trimSlash(baseUrl) + "/verify-email/" + token;
        String body = verifyEmail(user.getUsername(), link, expiryHours);
        String to = v.getEmail();
        AfterCommit.run(() -> mailService.send(to, "Confirm your email for PSA", body));
        return true;
    }

    /** Signed in: send a link for my own account. */
    @Transactional
    public EmailLinkResponse sendForSignedIn(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        if (user.getPeople() == null || user.getPeople().getEmail() == null || user.getPeople().getEmail().isBlank()) {
            throw new BadRequestException("Your account has no email address.");
        }
        if (user.isEmailVerified()) throw new BadRequestException("Your email is already confirmed.");
        sendFor(user);
        return new EmailLinkResponse(mailService.isEnabled());
    }

    /**
     * Add or change my own email (any signed-in account). It starts unconfirmed and a link is sent
     * to the new address. The person record is shared with the employee record, so that changes too.
     */
    @Transactional
    public EmailStatusResponse changeOwnEmail(UUID userId, String rawEmail, String currentPassword) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            // 400, not 401: the person is signed in, the password is just wrong
            throw new BadRequestException("Your current password is incorrect.");
        }
        People person = user.getPeople();
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        String current = person.getEmail();
        if (current != null && current.trim().equalsIgnoreCase(email)) {
            if (user.isEmailVerified()) throw new BadRequestException("That's already your email.");
            sendFor(user);
            return new EmailStatusResponse(current, false);
        }
        if (peopleRepository.existsByEmailIgnoreCaseAndIdNot(email, person.getId())) {
            throw new DuplicateResourceException("That email is already in use.");
        }

        person.setEmail(email);
        peopleRepository.save(person);
        verificationRepository.closeOpenForUser(user.getId(), Instant.now());   // links to the old address die
        redisCache.evictAllAfterCommit("employee", "employeeList");

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("email", Map.of("from", current == null ? "" : current, "to", email));
        auditService.log(user.getId(), new AuditEntry(AuditAction.UPDATE, "ACCOUNT", user.getId(), changes));

        sendFor(user);
        return new EmailStatusResponse(email, false);
    }

    /** Public resend form: same answer whether or not an account has the email. */
    @Transactional
    public EmailLinkResponse resend(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        List<User> matches = userRepository.findAllByEmail(email).stream()
                .filter(u -> CAN_VERIFY.contains(u.getStatus()) && !u.isEmailVerified())
                .toList();
        if (matches.size() == 1) sendFor(matches.getFirst());
        return new EmailLinkResponse(mailService.isEnabled());
    }

    @Transactional(readOnly = true)
    public EmailStatusResponse status(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        String email = user.getPeople() == null ? null : user.getPeople().getEmail();
        return new EmailStatusResponse(email, user.isEmailVerified());
    }

    @Transactional
    public EmailVerifiedResponse confirm(String token) {
        Instant now = Instant.now();
        EmailVerification v = verificationRepository.lockByTokenHash(Tokens.hash(token))
                .filter(x -> x.isOpen(now))
                .orElseThrow(EmailVerificationService::notFound);
        User user = v.getUser();
        String current = user.getPeople() == null ? null : user.getPeople().getEmail();
        if (!CAN_VERIFY.contains(user.getStatus()) || current == null || !current.trim().equalsIgnoreCase(v.getEmail())) {
            throw notFound();   // account disabled, or the email changed since the link was sent
        }
        user.markEmailVerified(v.getEmail(), now);
        userRepository.save(user);
        verificationRepository.closeOpenForUser(user.getId(), now);
        auditService.log(user.getId(), new AuditEntry(AuditAction.UPDATE, "ACCOUNT", user.getId(),
                Map.of("emailVerified", v.getEmail())));
        return new EmailVerifiedResponse(user.getUsername(), v.getEmail());
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("This confirmation link is invalid, already used, or has expired. Ask for a new one.");
    }

    private static String trimSlash(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private static String verifyEmail(String username, String link, long hours) {
        return """
                Hello,

                Please confirm that this email address belongs to the PSA account "%s".

                Open this link to confirm it:
                %s

                The link works once and expires in %d hours.
                If you didn't sign up for PSA, you can ignore this email.
                """.formatted(username, link, hours);
    }
}
