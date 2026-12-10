package com.example.psa.dto.request.contract;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
        List<UUID> projectIds,
        // survey id -> the employee number that survey gives this person (its own, not the PSA one)
        Map<UUID, @Size(max = 255, message = "Keep the project employee no. under 255 characters.") String> projectEmployeeNums
) {
    /** The number given for this survey, trimmed; blank or missing counts as none. */
    public String projectEmployeeNumFor(UUID projectId) {
        if (projectEmployeeNums == null) return null;
        String n = projectEmployeeNums.get(projectId);
        if (n == null) return null;
        n = n.strip();
        return n.isEmpty() ? null : n;
    }
}
