package com.example.psa.dto.response.contract;

import java.time.Instant;

/** One saved state of a contract's remarks and Unsatisfactory tag. */
public record ContractEvaluationHistoryResponse(
        String remarks,
        boolean unsatisfactory,
        String unsatisfactoryReason,
        String changedBy,
        Instant changedAt
) {
}
