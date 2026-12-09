package com.example.psa.dto.response.auth;

/** Mobile sign-in result. expiresIn is in seconds; the session itself lasts longer (see X-Access-Token). */
public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        ResponseMe user
) {}
