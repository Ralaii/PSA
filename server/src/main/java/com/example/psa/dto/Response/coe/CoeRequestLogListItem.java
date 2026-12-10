package com.example.psa.dto.response.coe;

import com.example.psa.enums.CoeRequestChannel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One row of the COE request log across all employees: the request and who it was for. */
public record CoeRequestLogListItem(
        UUID id,
        UUID employeeId,
        String employeeNumber,
        String employeeName,
        CoeRequestChannel channel,
        String purpose,
        LocalDate requestedOn,
        String referenceNumber,
        String coeNumber,
        String loggedBy,
        Instant createdAt,
        /* a saved PDF of the issued COE exists (entries logged before files were kept have none) */
        boolean hasPdf,
        /* only set when listing deleted entries */
        Instant deletedAt,
        String deletedBy
) {
}
