package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.entity.User;
import com.example.psa.exception.BadRequestException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.exception.UsernameTakenException;
import com.example.psa.repository.SessionRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.security.LoginAttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * My Profile › Sign-in & security: the signed-in person changes their own password or username.
 * Both need the current password, and wrong guesses count toward the same lockout as sign-in.
 */
@Service
@RequiredArgsConstructor
public class MyAccountService {
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttempts;
    private final MailService mailService;
    private final AuditService auditService;

    /** Sets a new password and signs out every other device (this one stays signed in). */
    @Transactional
    public void changePassword(UUID userId, UUID currentSessionId, String currentPassword, String newPassword) {
        User user = load(userId);
        checkCurrentPassword(user, currentPassword);
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BadRequestException("The new password must be different from the current one.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        int others = sessionRepository.revokeOthersForUser(userId, currentSessionId, Instant.now());

        auditService.log(userId, new AuditEntry(AuditAction.UPDATE, "ACCOUNT", userId,
                Map.of("password", "changed", "otherSessionsSignedOut", others)));

        if (user.isEmailVerified()) {
            String to = user.getPeople().getEmail();
            String body = """
                    Hello,

                    The password for the PSA account "%s" was just changed, and the account was signed out
                    on your other devices.

                    If this wasn't you, contact your administrator right away.
                    """.formatted(user.getUsername());
            AfterCommit.run(() -> mailService.send(to, "Your PSA password was changed", body));
        }
    }

    /** @return the new username */
    @Transactional
    public User changeUsername(UUID userId, String newUsername, String currentPassword) {
        User user = load(userId);
        checkCurrentPassword(user, currentPassword);
        String username = newUsername.trim();
        String old = user.getUsername();
        if (username.equals(old)) throw new BadRequestException("That's already your username.");
        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, userId)) {
            throw new UsernameTakenException("Username already exists");
        }
        user.setUsername(username);
        userRepository.saveAndFlush(user);
        loginAttempts.reset(old);

        auditService.log(userId, new AuditEntry(AuditAction.UPDATE, "ACCOUNT", userId,
                Map.of("username", Map.of("from", old, "to", username))));
        return user;
    }

    private User load(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }

    private void checkCurrentPassword(User user, String currentPassword) {
        String key = user.getUsername();
        if (loginAttempts.isLocked(key)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many wrong passwords. Try again in " + loginAttempts.lockMinutes() + " minutes.");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            loginAttempts.recordFailure(key);
            // 400, not 401: the person is signed in, only the password they typed is wrong
            throw new BadRequestException("Your current password is incorrect.");
        }
        loginAttempts.reset(key);
    }
}
