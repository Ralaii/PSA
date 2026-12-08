package com.example.psa.dto.response.dashboard;

import com.example.psa.enums.EmploymentCategory;

import java.time.LocalDate;
import java.util.UUID;

/** Dashboard > Contracts ending soon. */
public record ContractEndingRow(
        UUID id,
        String employeeNumber,
        String firstName,
        String lastName,
        String position,
        EmploymentCategory category,
        LocalDate endDate
) {}
