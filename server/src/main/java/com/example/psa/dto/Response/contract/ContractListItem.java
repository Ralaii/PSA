package com.example.psa.dto.response.contract;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

/** A row on the Contracts page: one contract, its period including extensions. */
public record ContractListItem(
        UUID id,
        UUID employeeId,
        String employeeNumber,
        String name,
        String positionName,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate effectiveEndDate,
        int extensionCount,
        boolean unsatisfactory,
        ContractStatus status
) implements Serializable {
}
