package com.example.psa.config;

import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.repository.UserRepository;
import com.example.psa.security.RlsContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * On startup, makes the account named by SUPERADMIN_USERNAME the Super Admin, but only while there
 * is none. Once one exists (including after an in-app transfer) the setting is ignored, so a restart
 * never undoes a transfer. To recover a lost Super Admin, change the role in the database.
 */
@Slf4j
@Component
public class SuperAdminBootstrap implements ApplicationRunner {
    private final UserRepository userRepository;
    private final TransactionTemplate tx;
    private final String username;

    public SuperAdminBootstrap(UserRepository userRepository, TransactionTemplate tx,
                               @Value("${app.superadmin.username:}") String username) {
        this.userRepository = userRepository;
        this.tx = tx;
        this.username = username == null ? "" : username.trim();
    }

    @Override
    public void run(ApplicationArguments args) {
        RlsContext.asSystem(() -> tx.executeWithoutResult(s -> apply()));
    }

    private void apply() {
        var existing = userRepository.findFirstByRole(Role.SUPERADMIN);
        if (existing.isPresent()) {
            if (!username.isEmpty() && !existing.get().getUsername().equals(username)) {
                log.info("Super Admin is {}; SUPERADMIN_USERNAME ({}) is only used while there is none",
                        existing.get().getUsername(), username);
            }
            return;
        }
        if (username.isEmpty()) {
            log.warn("No Super Admin: set SUPERADMIN_USERNAME to an existing account's username and restart");
            return;
        }
        userRepository.findByUsername(username).ifPresentOrElse(u -> promote(u), () ->
                log.warn("SUPERADMIN_USERNAME is '{}' but no account has that username; no Super Admin yet", username));
    }

    private void promote(User u) {
        Role before = u.getRole();
        u.setRole(Role.SUPERADMIN);
        u.setStatus(AccountStatus.ACTIVE);
        userRepository.saveAndFlush(u);
        log.info("{} is now the Super Admin (was {})", u.getUsername(), before);
    }
}
