package com.example.psa.dto.response.contract;

import java.time.LocalDate;
import java.util.List;

/**
 * Employee > Contracts: every contract (newest first) with its extensions, the current period,
 * and contract PDFs that aren't attached to any contract (older uploads, replaced scans).
 */
public record EmployeeContractResponse(
        LocalDate contractStartDate,
        LocalDate contractEndDate,
        List<ContractResponse> contracts,
        List<ContractFileResponse> files
) {
}
