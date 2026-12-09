package com.example.psa.controller;

import com.example.psa.dto.request.LoginRequest;
import com.example.psa.dto.request.RegisterRequest;
import com.example.psa.dto.response.auth.LoginResult;
import com.example.psa.dto.response.auth.RegisterResponse;
import com.example.psa.dto.response.auth.ResponseMe;
import com.example.psa.dto.response.auth.TokenResponse;
import org.springframework.beans.factory.annotation.Value;
import com.example.psa.security.AuthCookieFactory;
import com.example.psa.security.RlsContext;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthCookieFactory cookieFactory;

    @Value("${jwt.expiration}")
    private long jwtExpirationMs;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(RlsContext.asSystem(() -> authService.register(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ResponseMe> login(@Valid @RequestBody LoginRequest request) {
        // nobody is signed in yet: the app looks the account up on its own behalf
        LoginResult result = RlsContext.asSystem(() -> authService.login(request));

        ResponseCookie cookie = cookieFactory.create(result.jwt());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.response());
    }

    /**
     * Mobile sign-in: same check as /login, but the token comes back in the body instead of a
     * cookie. Send it as "Authorization: Bearer <token>". When it has expired but the session is
     * still alive, a response carries the renewed token in the X-Access-Token header.
     */
    @PostMapping("/token")
    public TokenResponse token(@Valid @RequestBody LoginRequest request) {
        LoginResult result = RlsContext.asSystem(() -> authService.login(request));
        return new TokenResponse(result.jwt(), "Bearer", jwtExpirationMs / 1000, result.response());
    }

    @GetMapping("/me")
    public ResponseMe me(@AuthenticationPrincipal TokenClaims claims) {
        return authService.getCurrentUser(claims);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal TokenClaims claims) {
        ResponseCookie clearedCookie = authService.logoutUser(claims);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .build();
    }
}