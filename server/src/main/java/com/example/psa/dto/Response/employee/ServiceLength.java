package com.example.psa.dto.response.employee;

import java.io.Serializable;

/**
 * Cumulative service recorded in this office: the exact inclusive days of every contract and
 * extension, gaps excluded, shown at 30 days to a month and 12 months to a year.
 * reviewDue is the staff review flag (1,800 days); it is not a CSE-PR eligibility decision.
 */
public record ServiceLength(long days, long years, long months, long remainingDays, boolean reviewDue)
        implements Serializable {
}
