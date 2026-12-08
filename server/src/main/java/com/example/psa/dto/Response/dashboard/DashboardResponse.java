package com.example.psa.dto.response.dashboard;

import java.time.LocalDate;
import java.util.List;

/** Everything the staff Dashboard shows, in one round trip. */
public record DashboardResponse(
        LocalDate asOf,
        Stats stats,
        List<TenureRow> longestServing,
        ContractsEnding contractsEnding
) {
    public record Stats(long personnel, long activeContracts, long coesThisMonth, long files, long filesBytes) {}

    /** Contracts that end within windowDays, including ones already past their end date. */
    public record ContractsEnding(int windowDays, long total, List<ContractEndingRow> items) {}
}
