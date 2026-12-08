package com.example.psa.dto.response.dashboard;

/** The Dashboard's employee figures, from one pass over employees. */
public record EmployeeCounts(Long personnel, Long activeContracts, Long contractsEnding) {}
