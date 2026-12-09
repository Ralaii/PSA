package com.example.psa.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        /** username: a username or a confirmed email (the field keeps its name for the mobile app). */
        @NotBlank(message = "Username or email is required") String username,
        @NotBlank(message = "Password is required") String password
) {}