package com.example.psa.dto.response.contract;

import java.time.LocalDate;
import java.util.List;

/**
 * Employee > View Contract: the contract period on the employee's record (either date may be
 * null) and the uploaded contract files, newest first.
 */
public record EmployeeContractResponse(
        LocalDate contractStart,
        LocalDate contractEnd,
        List<ContractFileResponse> files
) {}
