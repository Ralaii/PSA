package com.example.psa.dto.request;

import jakarta.validation.constraints.NotNull;

/** Deactivate (hide from dropdowns) or reactivate a branch. */
public record BranchActiveRequest(@NotNull Boolean active) {}
