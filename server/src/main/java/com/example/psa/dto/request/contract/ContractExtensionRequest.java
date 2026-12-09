package com.example.psa.dto.request.contract;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Add or edit an extension: it moves the contract's end date. */
public record ContractExtensionRequest(
        @NotNull(message = "Enter the start date.") LocalDate startDate,
        @NotNull(message = "Enter the new end date.") LocalDate endDate
) {
}
