package com.example.psa.dto.response.contract;

import java.time.LocalDate;

/** Computed, never stored: Active until the effective end date has passed. */
public enum ContractStatus {
    ACTIVE,
    END_OF_CONTRACT;

    public static ContractStatus of(LocalDate effectiveEnd, LocalDate today) {
        return effectiveEnd != null && effectiveEnd.isBefore(today) ? END_OF_CONTRACT : ACTIVE;
    }
}
