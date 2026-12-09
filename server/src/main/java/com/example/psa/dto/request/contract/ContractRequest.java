package com.example.psa.dto.request.contract;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Add or edit a contract. Surveys are the projects the contract covers (one or more).
 * No category here: every contract is Contractual (the server sets it).
 */
public record ContractRequest(
        @NotNull(message = "Choose a position.") UUID positionId,
        @Size(max = 255) String title,
        @NotNull(message = "Enter the start date.") LocalDate startDate,
        @NotNull(message = "Enter the end date.") LocalDate endDate,
        LocalDate trainingStart,
        LocalDate trainingEnd,
        @PositiveOrZero(message = "Training hours can't be negative.") Integer trainingHours,
        List<UUID> projectIds
) {
}
