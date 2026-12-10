package com.example.psa.dto.response.coe;

import com.example.psa.enums.CoeRequestChannel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record CoeRequestLogResponse(
        UUID id,
        CoeRequestChannel channel,
        String purpose,
        LocalDate requestedOn,
        String referenceNumber,
        String coeNumber,
        String loggedBy,
        Instant createdAt,
        boolean hasPdf
) {
}
