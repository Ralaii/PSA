package com.example.psa.service;

import com.example.psa.dto.response.employee.ServiceLength;
import com.example.psa.service.ServiceLengthCalculator.Period;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The worked cases from the paper (Chapter 3 test cases, Appendix B-7). */
class ServiceLengthCalculatorTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    private static Period p(String start, String end) {
        return new Period(LocalDate.parse(start), end == null ? null : LocalDate.parse(end));
    }

    private static void assertLength(ServiceLength s, long days, long y, long m, long d, boolean flag) {
        assertEquals(days, s.days(), "days");
        assertEquals(y, s.years(), "years");
        assertEquals(m, s.months(), "months");
        assertEquals(d, s.remainingDays(), "days left over");
        assertEquals(flag, s.reviewDue(), "review flag");
    }

    @Test
    void contractPlusExtension_31Plus28() {
        assertLength(ServiceLengthCalculator.of(List.of(p("2025-01-01", "2025-01-31"), p("2025-02-01", "2025-02-28")), TODAY),
                59, 0, 1, 29, false);
    }

    @Test
    void gapBetweenContractsIsExcluded_31Plus24() {
        assertLength(ServiceLengthCalculator.of(List.of(p("2025-01-01", "2025-01-31"), p("2025-02-05", "2025-02-28")), TODAY),
                55, 0, 1, 25, false);
    }

    @Test
    void twoContractsAcrossTheYear_184Plus150() {
        assertLength(ServiceLengthCalculator.of(List.of(p("2024-07-01", "2024-12-31"), p("2025-02-01", "2025-06-30")), TODAY),
                334, 0, 11, 4, false);
    }

    @Test
    void leapYearCountsFebruary29() {
        assertLength(ServiceLengthCalculator.of(List.of(p("2024-01-01", "2024-12-31")), TODAY), 366, 1, 0, 6, false);
    }

    @Test
    void oneDayBelowTheReviewPoint() {
        LocalDate start = LocalDate.of(2019, 1, 1);
        assertLength(ServiceLengthCalculator.of(List.of(new Period(start, start.plusDays(1_798))), TODAY),
                1_799, 4, 11, 29, false);
    }

    @Test
    void atTheReviewPoint_acrossProjects() {
        // two contracts on different surveys, consolidated under one person
        LocalDate a = LocalDate.of(2019, 1, 1);
        LocalDate b = a.plusDays(1_000);
        assertLength(ServiceLengthCalculator.of(List.of(new Period(a, b.minusDays(1)), new Period(b, b.plusDays(799))), TODAY),
                1_800, 5, 0, 0, true);
    }

    @Test
    void theFourteenContractCertificate() {
        assertLength(ServiceLengthCalculator.fromDays(1_746), 1_746, 4, 10, 6, false);
    }

    @Test
    void overlapsAreCountedOnce_andNoEndDateCountsToToday() {
        ServiceLength overlap = ServiceLengthCalculator.of(List.of(p("2025-01-01", "2025-01-31"), p("2025-01-20", "2025-02-10")), TODAY);
        assertEquals(41, overlap.days());

        ServiceLength open = ServiceLengthCalculator.of(List.of(p("2026-12-01", null)), TODAY);
        assertEquals(9, open.days());
        assertFalse(open.reviewDue());
        assertTrue(ServiceLengthCalculator.fromDays(2_000).reviewDue());
    }
}
