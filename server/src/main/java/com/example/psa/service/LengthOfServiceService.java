package com.example.psa.service;

import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.dashboard.TenureRow;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.repository.DashboardRepository;
import com.example.psa.repository.EmploymentContractRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Current personnel ranked by recorded service (every contract and extension, gaps excluded),
 * most first. Used by Employees › Length of Service and the dashboard card.
 */
@Service
@RequiredArgsConstructor
public class LengthOfServiceService {
    static final int MAX_PAGE_SIZE = 100;

    static final Set<EmploymentStatus> SEPARATED = Arrays.stream(EmploymentStatus.values())
            .filter(EmploymentStatus::isSeparated)
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(EmploymentStatus.class)));

    private final DashboardRepository dashboardRepository;
    private final EmploymentContractRepository contractRepository;

    /** Employees › Length of Service: search by name, employee no. or position; optionally only those due for review. */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public PageResponse<TenureRow> list(String q, boolean reviewOnly, int page, int size) {
        String term = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<TenureRow> rows = ranked(LocalDate.now()).stream()
                .filter(r -> !reviewOnly || r.serviceLength().reviewDue())
                .filter(r -> term.isEmpty() || matches(r, term))
                .toList();

        int pageSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        int totalPages = Math.max(1, (int) Math.ceil(rows.size() / (double) pageSize));
        int current = Math.clamp(page, 0, totalPages - 1);
        int from = current * pageSize;
        List<TenureRow> content = rows.subList(from, Math.min(from + pageSize, rows.size()));
        return new PageResponse<>(content, current, pageSize, rows.size(), totalPages);
    }

    /** Every current employee with their service length, most first (ties: earliest hire). */
    @Transactional(readOnly = true)
    public List<TenureRow> ranked(LocalDate today) {
        List<TenureRow> people = dashboardRepository.findCurrentPersonnel(SEPARATED);
        if (people.isEmpty()) return List.of();
        var periods = contractRepository.findPeriodsFor(people.stream().map(TenureRow::id).toList()).stream()
                .collect(Collectors.groupingBy(EmploymentContractRepository.Period::employeeId, Collectors.mapping(
                        p -> new ServiceLengthCalculator.Period(p.startDate(), p.endDate()), Collectors.toList())));
        // people come ordered by hire date, and the sort is stable, so ties keep that order
        return people.stream()
                .map(r -> r.withServiceLength(ServiceLengthCalculator.of(periods.getOrDefault(r.id(), List.of()), today)))
                .sorted(Comparator.comparingLong((TenureRow r) -> r.serviceLength().days()).reversed())
                .toList();
    }

    private static boolean matches(TenureRow r, String term) {
        String name = (Objects.toString(r.firstName(), "") + " " + Objects.toString(r.lastName(), ""));
        return Stream.of(name, r.employeeNumber(), r.position())
                .filter(Objects::nonNull)
                .anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(term));
    }
}
