package com.example.psa.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
        @NotBlank(message = "Email must not be empty")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email
) {}
