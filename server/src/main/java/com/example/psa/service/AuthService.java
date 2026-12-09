package com.example.psa.service;

import com.example.psa.dto.request.LoginRequest;
import com.example.psa.dto.request.RegisterRequest;
import com.example.psa.dto.response.auth.LoginResult;
import com.example.psa.dto.response.auth.RegisterResponse;
import com.example.psa.dto.response.auth.ResponseMe;
import com.example.psa.entity.People;
import com.example.psa.entity.User;
import com.example.psa.entity.UserSession;
import com.example.psa.enums.AccountStatus;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.UsernameTakenException;
import com.example.psa.repository.AuthRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.SessionRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.security.AuthCookieFactory;
import com.example.psa.security.CustomUserDetails;
import com.example.psa.security.JwtUtil;
import com.example.psa.security.LoginAttemptService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.example.psa.security.JwtUtil.TokenClaims;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseCookie;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SessionRepository sessionRepository;
    private final EmployeeRepository employeeRepository;
    private final AuthRepository authRepository;
    private final PeopleRepository peopleRepository;
    private final AuthCookieFactory authCookieFactory;
    private final LoginAttemptService loginAttempts;
    private final EmailVerificationService emailVerificationService;

    /** Longest a sign-in lasts, however active the user is (SESSION_MAX_DAYS). */
    @Value("${session.max-days:3}")
    private long sessionMaxDays = 3;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (userRepository.findByUsername(request.username()).isPresent()) {
            throw new UsernameTakenException("Username already exists");
        }

        String email = request.cleanEmail();
        if (email != null && peopleRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("That email is already in use.");
        }

        String saltedAndHashedPassword = passwordEncoder.encode(request.password());
        People people = peopleRepository.save(request.toPeople());
        User user = request.toEntity(saltedAndHashedPassword, people);

        try {
            User savedUser = userRepository.saveAndFlush(user);
            if (email != null) emailVerificationService.sendFor(savedUser);
            return new RegisterResponse(savedUser.getUsername());
        } catch (DataIntegrityViolationException e) {
            throw new UsernameTakenException("Username already exists");
        }
    }

    /**
     * Sign-in accepts a username or a confirmed email. Only confirmed addresses count, so nobody can
     * claim someone else's email to take over (or block) their email sign-in. An unknown or
     * ambiguous email is left as-is and simply fails like a wrong username.
     */
    String resolveUsername(String identifier) {
        String id = identifier.trim();
        if (!id.contains("@") || userRepository.findByUsername(id).isPresent()) return id;
        List<User> matches = userRepository.findAllByEmail(id).stream().filter(User::isEmailVerified).toList();
        return matches.size() == 1 ? matches.getFirst().getUsername() : id;
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        // lockout is per account, whichever of username or email was typed
        String username = resolveUsername(request.username());
        if (loginAttempts.isLocked(username)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed sign-in attempts. Try again in "
                            + loginAttempts.lockMinutes() + " minutes.");
        }

        Authentication accountAuthentication;
        try {
            accountAuthentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            username,
                            request.password()
                    )
            );
        } catch (BadCredentialsException e) {
            loginAttempts.recordFailure(username);
            throw e;
        }
        loginAttempts.reset(username);

        Object principal = accountAuthentication.getPrincipal();
        if (!(principal instanceof  CustomUserDetails userDetails)) {
            throw new BadCredentialsException("Bad credentials");
        }

        User user = userDetails.getUser();

        if (!hasAuthorizedRole(userDetails)) {
            throw new AccessDeniedException("Unauthorized access");
        }

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new AccessDeniedException("Account is not active");
        }

        Instant now = Instant.now();
        UserSession session = new UserSession();
        session.setUser(user);
        session.setLastSeenAt(now);
        session.setExpiresAt(now.plus(Duration.ofDays(sessionMaxDays)));
        sessionRepository.save(session);

        String jwt = jwtUtil.generateToken(
                user.getId(),
                session.getId(),
                user.getUsername(),
                user.getRole()
        );

        String name = employeeRepository
                .findEmployeeNameByUserId(user.getId())
                .orElse(user.getUsername());

        return new LoginResult(
                jwt,
                ResponseMe.from(user, name)
        );
    }

    @Transactional(readOnly = true)
    public ResponseMe getCurrentUser(TokenClaims claims) {
        String name = employeeRepository
                .findEmployeeNameByUserId(claims.userId())
                .orElse(claims.username());

        return ResponseMe.from(claims, name);
    }

    @Transactional
    public ResponseCookie logoutUser(TokenClaims claims) {
        if (claims != null && claims.sessionId() != null) {
            authRepository.revokeSession(claims.sessionId(), Instant.now());
        }
        return authCookieFactory.clear();
    }

    private boolean hasAuthorizedRole(CustomUserDetails userDetails) {
        return userDetails.getAuthorities()
                .stream()
                .anyMatch(a -> ALLOWED_ROLES.contains(a.getAuthority()));
    }

    private static final Set<String> ALLOWED_ROLES =
            Set.of("ROLE_SUPERADMIN", "ROLE_ADMIN", "ROLE_HR", "ROLE_USER", "ROLE_APPLICANT");
}