package com.example.psa.service;

import com.example.psa.dto.response.dashboard.DashboardResponse;
import com.example.psa.dto.response.dashboard.EmployeeCounts;
import com.example.psa.dto.response.dashboard.FileTotals;
import com.example.psa.dto.response.dashboard.DashboardResponse.ContractsEnding;
import com.example.psa.dto.response.dashboard.DashboardResponse.Stats;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.repository.DashboardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {
    /** Contracts ending within this many days show under "Contracts ending soon". */
    static final int CONTRACT_WINDOW_DAYS = 90;
    static final int LIST_LIMIT = 6;

    private static final Set<EmploymentStatus> SEPARATED = Arrays.stream(EmploymentStatus.values())
            .filter(EmploymentStatus::isSeparated)
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(EmploymentStatus.class)));

    private final DashboardRepository dashboardRepository;
    private final LengthOfServiceService lengthOfServiceService;
    private final RedisCache redisCache;

    /** Seven count/list queries per load; cached briefly (keyed by day) instead of evicted on every write. */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        return redisCache.getOrLoad(
                "dashboard",
                today.toString(),
                new TypeReference<DashboardResponse>() {},
                RedisCache.DASHBOARD_TTL,
                () -> loadDashboard(zone, today)
        );
    }

    /** Current personnel with the most recorded service (contracts and extensions), most first. */
    private java.util.List<com.example.psa.dto.response.dashboard.TenureRow> longestServing(LocalDate today) {
        return lengthOfServiceService.ranked(today).stream().limit(LIST_LIMIT).toList();
    }

    private DashboardResponse loadDashboard(ZoneId zone, LocalDate today) {
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate contractUntil = today.plusDays(CONTRACT_WINDOW_DAYS);

        EmployeeCounts employees = dashboardRepository.employeeCounts(SEPARATED, today, contractUntil);
        FileTotals files = dashboardRepository.fileTotals();

        Stats stats = new Stats(
                employees.personnel(),
                employees.activeContracts(),
                dashboardRepository.countCoesIssued(monthStart, monthStart.plusMonths(1)),
                files.files(),
                files.bytes()
        );

        ContractsEnding contracts = new ContractsEnding(
                CONTRACT_WINDOW_DAYS,
                employees.contractsEnding(),
                dashboardRepository.findContractsEnding(SEPARATED, contractUntil, PageRequest.of(0, LIST_LIMIT))
        );

        return new DashboardResponse(
                today,
                stats,
                longestServing(today),
                contracts
        );
    }
}
