package com.example.psa.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Add or edit a branch (Settings > Masterlist > Branches). */
public record BranchRequest(
        @NotBlank(message = "Branch name is required")
        @Size(max = 255, message = "Branch name is too long")
        String name,

        /* optional, e.g. the address */
        @Size(max = 255, message = "Location is too long")
        String location
) {}
