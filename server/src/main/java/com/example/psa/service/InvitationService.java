package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.AcceptInvitationRequest;
import com.example.psa.dto.response.auth.RegisterResponse;
import com.example.psa.dto.response.invitation.CreatedInvitationResponse;
import com.example.psa.dto.response.invitation.InvitationPreview;
import com.example.psa.dto.response.invitation.InvitationResponse;
import com.example.psa.entity.Invitation;
import com.example.psa.entity.People;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.exception.BadRequestException;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.exception.UsernameTakenException;
import com.example.psa.repository.InvitationRepository;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Settings > Accounts > Invite. An admin invites an email address as HR or Admin; the person opens
 * the link, picks a username and password, and the account is active straight away.
 */
@Service
@RequiredArgsConstructor
public class InvitationService {
    static final Set<Role> INVITABLE_ROLES = Set.of(Role.HR, Role.ADMIN);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter EXPIRY_FORMAT =
            DateTimeFormatter.ofPattern("MMMM d, yyyy h:mm a", Locale.ENGLISH).withZone(ZoneId.of("Asia/Manila"));

    private final InvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final PeopleRepository peopleRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final AuditService auditService;

    @Value("${app.invite.expiry-days:7}")
    private long expiryDays = 7;

    /** Where the web app runs; the link is {baseUrl}/invite/{token}. */
    @Value("${app.base-url:http://localhost:5173}")
    private String baseUrl = "http://localhost:5173";

    // ---- admin ----

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CreatedInvitationResponse create(UUID actorUserId, String rawEmail, Role role) {
        if (!INVITABLE_ROLES.contains(role)) {
            throw new BadRequestException("An invitation can only be for the HR or Admin role.");
        }
        if (role == Role.ADMIN && userRepository.findById(actorUserId)
                .map(u -> u.getRole() != Role.SUPERADMIN).orElse(true)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Super Admin can invite Admins.");
        }
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with that email already exists.");
        }
        if (invitationRepository.existsOpenForEmail(email, now)) {
            throw new DuplicateResourceException("That email already has an open invitation. Revoke it first to send a new one.");
        }

        String token = newToken();
        Invitation inv = new Invitation();
        inv.setEmail(email);
        inv.setRole(role);
        inv.setTokenHash(hash(token));
        inv.setInvitedBy(actorUserId);
        inv.setCreatedAt(now);
        inv.setExpiresAt(now.plus(Duration.ofDays(expiryDays)));
        invitationRepository.saveAndFlush(inv);

        String link = trimSlash(baseUrl) + "/invite/" + token;
        boolean emailed = mailService.send(email, "You're invited to PSA", inviteEmail(role, link, inv.getExpiresAt()));

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("email", email);
        changes.put("role", role.name());
        changes.put("emailed", emailed);
        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, "INVITATION", inv.getId(), changes));

        return new CreatedInvitationResponse(inv.getId(), email, role, inv.getExpiresAt(), link, emailed,
                mailService.isEnabled());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<InvitationResponse> listOpen() {
        return invitationRepository.findOpen(Instant.now()).stream().map(InvitationResponse::from).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void revoke(UUID actorUserId, UUID id) {
        Invitation inv = invitationRepository.findById(id)
                .filter(i -> i.isOpen(Instant.now()))
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found or no longer open."));
        inv.setRevokedAt(Instant.now());
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, "INVITATION", inv.getId(),
                Map.of("email", inv.getEmail())));
    }

    // ---- public (the invite link) ----

    @Transactional(readOnly = true)
    public InvitationPreview preview(String token) {
        Invitation inv = invitationRepository.findByTokenHash(hash(token))
                .filter(i -> i.isOpen(Instant.now()))
                .orElseThrow(InvitationService::notFound);
        return new InvitationPreview(inv.getEmail(), inv.getRole(), inv.getExpiresAt());
    }

    @Transactional
    public RegisterResponse accept(String token, AcceptInvitationRequest req) {
        Instant now = Instant.now();
        Invitation inv = invitationRepository.lockByTokenHash(hash(token))
                .filter(i -> i.isOpen(now))
                .orElseThrow(InvitationService::notFound);

        String username = req.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new UsernameTakenException("Username already exists");
        }
        if (userRepository.existsByEmail(inv.getEmail())) {
            throw new DuplicateResourceException("An account with that email already exists.");
        }

        // An employee record may already have this email: the account joins that person.
        People person = peopleRepository.findFirstByEmailIgnoreCase(inv.getEmail())
                .filter(p -> !userRepository.existsByPeopleId(p.getId()))
                .orElseGet(() -> {
                    People p = new People();
                    p.setFirstName(req.firstName().trim());
                    p.setLastName(req.lastName().trim());
                    p.setEmail(inv.getEmail());
                    return peopleRepository.save(p);
                });

        User user = new User();
        user.setPeople(person);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setRole(inv.getRole());
        user.setStatus(AccountStatus.ACTIVE);
        user = userRepository.saveAndFlush(user);

        inv.setAcceptedAt(now);
        inv.setAcceptedUserId(user.getId());

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("username", username);
        changes.put("role", inv.getRole().name());
        changes.put("invitation", inv.getId().toString());
        auditService.log(user.getId(), new AuditEntry(AuditAction.CREATE, "ACCOUNT", user.getId(), changes));
        return new RegisterResponse(user.getUsername());
    }

    // ---- helpers ----

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("This invitation link is invalid, already used, or has expired. Ask an admin for a new one.");
    }

    private static String newToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String trimSlash(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private static String inviteEmail(Role role, String link, Instant expiresAt) {
        String roleName = role == Role.ADMIN ? "Admin" : "HR";
        return """
                Hello,

                You've been invited to join PSA as %s.

                Open this link to choose your username and password:
                %s

                The link works once and expires on %s.
                If you weren't expecting this, you can ignore this email.
                """.formatted(roleName, link, EXPIRY_FORMAT.format(expiresAt));
    }
}
