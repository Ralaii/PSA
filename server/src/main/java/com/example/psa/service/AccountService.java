package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.account.AccountResponse;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.SessionRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Settings > Accounts (ADMIN only). Admins grant staff access by giving a signed-up account
 * the HR or ADMIN role, and revoke it by suspending the account. The JWT filter reloads the
 * user on every request, so both take effect on the person's next request.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AccountService {
    /** Roles an admin can hand out from Settings. */
    static final Set<Role> ASSIGNABLE_ROLES = Set.of(Role.HR, Role.ADMIN);
    /** Statuses an admin can set from Settings: on (ACTIVE) or off (SUSPENDED). */
    static final Set<AccountStatus> ASSIGNABLE_STATUSES = Set.of(AccountStatus.ACTIVE, AccountStatus.SUSPENDED);

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<AccountResponse> list(UUID actorUserId) {
        return userRepository.findAccounts().stream()
                .map(a -> a.withSelf(a.id().equals(actorUserId)))
                .toList();
    }

    @Transactional
    public AccountResponse changeRole(UUID actorUserId, UUID userId, Role role) {
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw new IllegalArgumentException("An account can only be given the HR or Admin role.");
        }
        User user = load(userId);
        refuseSelf(actorUserId, user, "change your own role");
        Role before = user.getRole();
        if (before == role) return toResponse(user, actorUserId);

        if (before == Role.ADMIN) requireAnotherActiveAdmin(user, "remove the Admin role from");
        user.setRole(role);
        // a newly granted account should work straight away
        AccountStatus statusBefore = user.getStatus();
        if (statusBefore != AccountStatus.ACTIVE && !ASSIGNABLE_ROLES.contains(before)) {
            user.setStatus(AccountStatus.ACTIVE);
        }
        userRepository.saveAndFlush(user);

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("username", user.getUsername());
        changes.put("role", Map.of("from", before.name(), "to", role.name()));
        if (statusBefore != user.getStatus()) {
            changes.put("status", Map.of("from", statusBefore.name(), "to", user.getStatus().name()));
        }
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "ACCOUNT", user.getId(), changes));
        return toResponse(user, actorUserId);
    }

    @Transactional
    public AccountResponse changeStatus(UUID actorUserId, UUID userId, AccountStatus status) {
        if (!ASSIGNABLE_STATUSES.contains(status)) {
            throw new IllegalArgumentException("An account can only be set to Active or Suspended.");
        }
        User user = load(userId);
        refuseSelf(actorUserId, user, "revoke or restore your own access");
        AccountStatus before = user.getStatus();
        if (before == status) return toResponse(user, actorUserId);

        if (status != AccountStatus.ACTIVE && user.getRole() == Role.ADMIN) {
            requireAnotherActiveAdmin(user, "suspend");
        }
        user.setStatus(status);
        userRepository.saveAndFlush(user);
        if (status != AccountStatus.ACTIVE) {
            // signs them out everywhere, on top of the per-request status check
            sessionRepository.revokeAllForUser(user.getId(), Instant.now());
        }

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("username", user.getUsername());
        changes.put("status", Map.of("from", before.name(), "to", status.name()));
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "ACCOUNT", user.getId(), changes));
        return toResponse(user, actorUserId);
    }

    private User load(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }

    private static void refuseSelf(UUID actorUserId, User user, String what) {
        if (user.getId().equals(actorUserId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can't " + what + ". Ask another admin to do it.");
        }
    }

    /** Keeps at least one active admin, so nobody is locked out of Settings. */
    private void requireAnotherActiveAdmin(User user, String what) {
        boolean isActiveAdmin = user.getRole() == Role.ADMIN && user.getStatus() == AccountStatus.ACTIVE;
        long activeAdmins = userRepository.countByRoleAndStatus(Role.ADMIN, AccountStatus.ACTIVE);
        if (isActiveAdmin && activeAdmins <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can't " + what + " the last active admin.");
        }
    }

    private static AccountResponse toResponse(User u, UUID actorUserId) {
        var p = u.getPeople();
        return new AccountResponse(u.getId(), u.getUsername(),
                p == null ? null : p.getFirstName(), p == null ? null : p.getLastName(),
                p == null ? null : p.getEmail(),
                u.getRole(), u.getStatus(), u.getCreatedAt(), u.getId().equals(actorUserId));
    }
}
