package com.example.psa.controller;

import com.example.psa.dto.request.ForgotPasswordRequest;
import com.example.psa.dto.request.ResetPasswordRequest;
import com.example.psa.dto.response.password.ForgotPasswordResponse;
import com.example.psa.dto.response.password.PasswordResetPreview;
import com.example.psa.security.RlsContext;
import com.example.psa.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Forgot password. Public: the emailed link's token is the proof. */
@RestController
@RequestMapping("/api/auth/password")
@RequiredArgsConstructor
public class PasswordResetController {
    private final PasswordResetService resetService;

    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ForgotPasswordResponse forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        return RlsContext.asSystem(() -> resetService.request(request.email()));
    }

    @GetMapping("/reset/{token}")
    public PasswordResetPreview preview(@PathVariable String token) {
        return RlsContext.asSystem(() -> resetService.preview(token));
    }

    @PostMapping("/reset/{token}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@PathVariable String token, @Valid @RequestBody ResetPasswordRequest request) {
        RlsContext.asSystem(() -> resetService.reset(token, request.password()));
    }
}
