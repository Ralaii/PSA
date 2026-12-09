package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.account.AccountResponse;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.PeopleRepository;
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
 * Settings > Accounts (ADMIN and SUPERADMIN). Who may change whom:
 * <ul>
 *   <li>the Super Admin: everyone except themselves (HR, Admins, sign-ups), and can hand the role on;</li>
 *   <li>an Admin: sign-ups and HR only (approving gives HR); Admins and the Super Admin are off limits;</li>
 *   <li>nobody changes the Super Admin's account here.</li>
 * </ul>
 * The JWT filter reloads the user on every request, so changes take effect on the person's next request.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AccountService {
    /** Roles an admin can hand out from Settings. */
    static final Set<Role> ASSIGNABLE_ROLES = Set.of(Role.HR, Role.ADMIN);
    /**
     * Statuses an admin can set from Settings: on (ACTIVE), off (SUSPENDED), or back to awaiting
     * approval (PENDING, only for sign-ups that were never given a staff role).
     */
    static final Set<AccountStatus> ASSIGNABLE_STATUSES =
            Set.of(AccountStatus.ACTIVE, AccountStatus.SUSPENDED, AccountStatus.PENDING);
    /** States a sign-up (never approved) can be deleted from. */
    static final Set<AccountStatus> REJECTABLE_STATUSES =
            Set.of(AccountStatus.PENDING, AccountStatus.SUSPENDED, AccountStatus.INACTIVE);

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final AuditService auditService;
    private final PeopleRepository peopleRepository;

    @Transactional(readOnly = true)
    public List<AccountResponse> list(UUID actorUserId) {
        return userRepository.findAccounts().stream()
                .map(a -> a.withSelf(a.id().equals(actorUserId)))
                .toList();
    }

    @Transactional
    public AccountResponse changeRole(UUID actorUserId, UUID userId, Role role) {
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw new BadRequestException("An account can only be given the HR or Admin role.");
        }
        User user = load(userId);
        refuseSelf(actorUserId, user, "change your own role");
        User actor = load(actorUserId);
        requireCanManage(actor, user);
        if (role == Role.ADMIN && actor.getRole() != Role.SUPERADMIN) {
            throw forbidden("Only the Super Admin can give the Admin role.");
        }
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
            throw new BadRequestException("An account can only be set to Active, Disabled or Awaiting approval.");
        }
        User user = load(userId);
        // a sign-up (APPLICANT) is activated by approving it, i.e. giving it a staff role
        boolean signUp = user.getRole() == Role.APPLICANT;
        if (status == AccountStatus.PENDING && !signUp) {
            throw new BadRequestException("Only sign-ups can be sent back to awaiting approval.");
        }
        if (status == AccountStatus.ACTIVE && signUp) {
            throw new BadRequestException("Approve this sign-up (give it a staff role) to activate it.");
        }
        refuseSelf(actorUserId, user, "revoke or restore your own access");
        requireCanManage(load(actorUserId), user);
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

    /**
     * Turns down a sign-up that was never approved (awaiting approval or disabled): the account is deleted, and so is
     * the person behind it unless an employee record, application or file uses them.
     */
    @Transactional
    public void rejectPending(UUID actorUserId, UUID userId) {
        User user = load(userId);
        requireCanManage(load(actorUserId), user);
        if (user.getRole() != Role.APPLICANT || !REJECTABLE_STATUSES.contains(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only sign-ups that were never approved can be deleted. Disable staff accounts instead.");
        }
        var person = user.getPeople();
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("username", user.getUsername());
        changes.put("email", person == null ? null : person.getEmail());

        userRepository.delete(user);
        userRepository.flush();
        if (person != null && !peopleRepository.isReferencedOutsideAccount(person.getId())) {
            peopleRepository.delete(person);
        }
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, "ACCOUNT", userId, changes));
    }

    /**
     * The Super Admin hands their role to an active Admin and becomes a regular Admin.
     * There is always exactly one Super Admin (also enforced by a unique index).
     */
    @Transactional
    public AccountResponse transferSuperAdmin(UUID actorUserId, UUID userId) {
        User actor = load(actorUserId);
        if (actor.getRole() != Role.SUPERADMIN) {
            throw forbidden("Only the Super Admin can hand on the Super Admin role.");
        }
        User target = load(userId);
        refuseSelf(actorUserId, target, "hand the Super Admin role to yourself");
        if (target.getRole() != Role.ADMIN || target.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("The Super Admin role can only go to an active Admin.");
        }
        // demote first: only one SUPERADMIN row may exist at any moment
        actor.setRole(Role.ADMIN);
        userRepository.saveAndFlush(actor);
        target.setRole(Role.SUPERADMIN);
        userRepository.saveAndFlush(target);

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("username", target.getUsername());
        changes.put("role", Map.of("from", Role.ADMIN.name(), "to", Role.SUPERADMIN.name()));
        changes.put("previousSuperAdmin", actor.getUsername());
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "ACCOUNT", target.getId(), changes));
        return toResponse(target, actorUserId);
    }

    /** The Super Admin is untouchable; Admins can't change other Admins. */
    private static void requireCanManage(User actor, User target) {
        if (target.getRole() == Role.SUPERADMIN) {
            throw forbidden("The Super Admin's account can't be changed here.");
        }
        if (target.getRole() == Role.ADMIN && actor.getRole() != Role.SUPERADMIN) {
            throw forbidden("Only the Super Admin can change Admin accounts.");
        }
    }

    private static ResponseStatusException forbidden(String why) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, why);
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

    /** Keeps at least one active admin (Admin or Super Admin), so nobody is locked out of Settings. */
    private void requireAnotherActiveAdmin(User user, String what) {
        boolean isActiveAdmin = user.getRole() == Role.ADMIN && user.getStatus() == AccountStatus.ACTIVE;
        long activeAdmins = userRepository.countByRoleInAndStatus(
                Set.of(Role.ADMIN, Role.SUPERADMIN), AccountStatus.ACTIVE);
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
                u.getRole(), u.getStatus(), u.getCreatedAt(), u.getId().equals(actorUserId), u.isEmailVerified());
    }
}
