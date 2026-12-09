package com.example.psa.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChangeUsernameRequest(
        @NotBlank(message = "Username required")
        @Size(min = 4, max = 20, message = "Username must be between 4 and 20 characters")
        // no "@": anything with one is read as an email at sign-in
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Use only letters, numbers, dots, dashes and underscores")
        String username,

        @NotBlank(message = "Enter your current password")
        String currentPassword
) {}
