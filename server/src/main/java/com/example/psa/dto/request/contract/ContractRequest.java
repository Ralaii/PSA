package com.example.psa.dto.request.contract;

import com.example.psa.enums.EmploymentCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Add or edit a contract. Surveys are the projects the contract covers (one or more). */
public record ContractRequest(
        @NotNull(message = "Choose a position.") UUID positionId,
        @NotNull(message = "Choose a category.") EmploymentCategory employmentCategory,
        @Size(max = 255) String title,
        @NotNull(message = "Enter the start date.") LocalDate startDate,
        @NotNull(message = "Enter the end date.") LocalDate endDate,
        LocalDate trainingStart,
        LocalDate trainingEnd,
        @PositiveOrZero(message = "Training hours can't be negative.") Integer trainingHours,
        List<UUID> projectIds
) {
}
