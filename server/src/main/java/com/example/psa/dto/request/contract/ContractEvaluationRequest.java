package com.example.psa.dto.request.contract;

import jakarta.validation.constraints.Size;

/** Supervisor remarks and the Unsatisfactory tag on one contract; a tag needs its reason. */
public record ContractEvaluationRequest(
        @Size(max = 5000, message = "Keep the remarks under 5,000 characters.") String remarks,
        boolean unsatisfactory,
        @Size(max = 2000, message = "Keep the reason under 2,000 characters.") String unsatisfactoryReason
) {
}
