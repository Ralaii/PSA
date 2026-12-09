package com.example.psa.controller;

import com.example.psa.dto.request.ChangeEmailRequest;
import com.example.psa.dto.request.ForgotPasswordRequest;
import com.example.psa.dto.response.email.EmailLinkResponse;
import com.example.psa.dto.response.email.EmailStatusResponse;
import com.example.psa.dto.response.email.EmailVerifiedResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.security.RlsContext;
import com.example.psa.service.EmailVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Email confirmation. status and send are for the signed-in account; resend and verify are public
 * (sign-ups awaiting approval can't sign in, and the emailed token is the proof).
 */
@RestController
@RequestMapping("/api/auth/email")
@RequiredArgsConstructor
public class EmailVerificationController {
    private final EmailVerificationService verificationService;

    @GetMapping("/status")
    public EmailStatusResponse status(@AuthenticationPrincipal TokenClaims claims) {
        return verificationService.status(claims.userId());
    }

    /** Add or change my own email; a confirmation link goes to the new address. */
    @PutMapping
    public EmailStatusResponse change(@AuthenticationPrincipal TokenClaims claims,
                                      @Valid @RequestBody ChangeEmailRequest request) {
        return verificationService.changeOwnEmail(claims.userId(), request.email(), request.currentPassword());
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EmailLinkResponse send(@AuthenticationPrincipal TokenClaims claims) {
        return verificationService.sendForSignedIn(claims.userId());
    }

    @PostMapping("/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EmailLinkResponse resend(@Valid @RequestBody ForgotPasswordRequest request) {
        return RlsContext.asSystem(() -> verificationService.resend(request.email()));
    }

    @PostMapping("/verify/{token}")
    public EmailVerifiedResponse verify(@PathVariable String token) {
        return RlsContext.asSystem(() -> verificationService.confirm(token));
    }
}
