package com.example.psa.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Add or change my own email. The current password proves it's really me at the keyboard. */
public record ChangeEmailRequest(
        @NotBlank(message = "Email must not be empty")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Enter your current password")
        String currentPassword
) {}
