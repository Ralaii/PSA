package com.example.psa.dto.response.dashboard;

import java.time.LocalDate;
import java.util.UUID;

/** Dashboard > Length of service: current personnel with the most recorded service. */
public record TenureRow(
        UUID id,
        String employeeNumber,
        String firstName,
        String lastName,
        String position,
        LocalDate hireDate,
        com.example.psa.dto.response.employee.ServiceLength serviceLength
) {
    /** From the query; the service length is added after. */
    public TenureRow(UUID id, String employeeNumber, String firstName, String lastName, String position, LocalDate hireDate) {
        this(id, employeeNumber, firstName, lastName, position, hireDate, null);
    }

    public TenureRow withServiceLength(com.example.psa.dto.response.employee.ServiceLength s) {
        return new TenureRow(id, employeeNumber, firstName, lastName, position, hireDate, s);
    }
}
