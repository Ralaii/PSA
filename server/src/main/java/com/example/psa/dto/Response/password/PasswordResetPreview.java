package com.example.psa.dto.response.password;

import java.time.Instant;

/** Shown on the reset page so the person knows which account they're changing. */
public record PasswordResetPreview(String username, Instant expiresAt) {}
