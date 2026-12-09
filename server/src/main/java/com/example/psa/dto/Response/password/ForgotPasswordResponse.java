package com.example.psa.dto.response.password;

/** Says nothing about whether an account has the email; only whether this server can send email. */
public record ForgotPasswordResponse(boolean mailConfigured) {}
