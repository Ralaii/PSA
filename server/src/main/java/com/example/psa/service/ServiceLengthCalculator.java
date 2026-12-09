package com.example.psa.service;

import com.example.psa.dto.response.employee.ServiceLength;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Length of service, as the paper sets it out (Appendix B-7, BR-3/BR-4):
 * 1. each contract and each extension counts its exact inclusive calendar days, start to end
 *    (February 29 included);
 * 2. gaps between contracts are not counted;
 * 3. the total converts at 30 days to a month and 12 months to a year;
 * 4. at 1,800 days (five years) staff see a review flag.
 *
 * Overlaps are refused when contracts are saved, but are merged here anyway so a day is never
 * counted twice. A contract with no end date (older records) counts up to today.
 */
public final class ServiceLengthCalculator {
    public static final int DAYS_PER_MONTH = 30;
    public static final int MONTHS_PER_YEAR = 12;
    public static final long REVIEW_DAYS = 1_800;

    public record Period(LocalDate start, LocalDate end) {}

    private ServiceLengthCalculator() {}

    public static ServiceLength of(Collection<Period> periods, LocalDate today) {
        List<Period> sorted = new ArrayList<>(periods.stream()
                .filter(p -> p != null && p.start() != null)
                .map(p -> new Period(p.start(), Objects.requireNonNullElse(p.end(), today)))
                .filter(p -> !p.end().isBefore(p.start()))
                .toList());
        sorted.sort(Comparator.comparing(Period::start));

        long days = 0;
        LocalDate runStart = null;
        LocalDate runEnd = null;
        for (Period p : sorted) {
            if (runEnd != null && !p.start().isAfter(runEnd)) {   // overlaps the current run
                if (p.end().isAfter(runEnd)) runEnd = p.end();
                continue;
            }
            if (runEnd != null) days += inclusiveDays(runStart, runEnd);
            runStart = p.start();
            runEnd = p.end();
        }
        if (runEnd != null) days += inclusiveDays(runStart, runEnd);
        return fromDays(days);
    }

    public static ServiceLength fromDays(long days) {
        long totalMonths = days / DAYS_PER_MONTH;
        return new ServiceLength(days, totalMonths / MONTHS_PER_YEAR, totalMonths % MONTHS_PER_YEAR,
                days % DAYS_PER_MONTH, days >= REVIEW_DAYS);
    }

    static long inclusiveDays(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end) + 1;
    }
}
