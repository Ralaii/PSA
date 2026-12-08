package com.example.psa.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePositionRequest(
        @NotBlank(message = "Position name is required")
        @Size(max = 255, message = "Position name is too long")
        String name
) {}
