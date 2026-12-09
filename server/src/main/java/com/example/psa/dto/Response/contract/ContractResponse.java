package com.example.psa.dto.response.contract;

import com.example.psa.enums.EmploymentCategory;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * One contract or extension. On a contract, effectiveEndDate is the latest end among it and its
 * extensions, and status follows it; extensions are listed oldest first.
 */
public record ContractResponse(
        UUID id,
        UUID parentId,
        String title,
        UUID positionId,
        String positionName,
        EmploymentCategory employmentCategory,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate effectiveEndDate,
        ContractStatus status,
        LocalDate trainingStart,
        LocalDate trainingEnd,
        Integer trainingHours,
        List<ContractProjectRef> projects,
        ContractFileResponse file,
        Instant createdAt,
        String remarks,
        boolean unsatisfactory,
        String unsatisfactoryReason,
        String evaluatedBy,
        Instant evaluatedAt,
        List<ContractResponse> extensions
) {
}
