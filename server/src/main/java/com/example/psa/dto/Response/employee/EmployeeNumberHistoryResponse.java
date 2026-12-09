package com.example.psa.dto.response.employee;

import java.time.Instant;

/** One earlier employee number: what it was, what replaced it, the year hired, when and by whom. */
public record EmployeeNumberHistoryResponse(
        String oldNumber,
        String newNumber,
        Integer yearHired,
        Instant changedAt,
        String changedBy
) {
}
