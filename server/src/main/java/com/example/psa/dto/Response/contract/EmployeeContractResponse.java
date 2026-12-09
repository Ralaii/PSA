package com.example.psa.dto.response.contract;

import java.time.LocalDate;
import java.util.List;

/**
 * Employee > Contracts: every contract (newest first) with its extensions, the current period,
 * contract PDFs that aren't attached to any contract (older uploads, replaced scans), and the
 * contracts tagged Unsatisfactory (the rehire warning).
 */
public record EmployeeContractResponse(
        LocalDate contractStartDate,
        LocalDate contractEndDate,
        List<ContractResponse> contracts,
        List<ContractFileResponse> files,
        List<RehireFlag> rehireFlags,
        com.example.psa.dto.response.employee.ServiceLength serviceLength
) {
}
