package com.example.psa.dto.response.dashboard;

import java.time.LocalDate;
import java.util.UUID;

/** Dashboard > Length of service. */
public record TenureRow(
        UUID id,
        String employeeNumber,
        String firstName,
        String lastName,
        String position,
        LocalDate hireDate
) {}
