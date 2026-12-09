package com.example.psa.dto.response.contract;

import java.time.LocalDate;
import java.util.UUID;

/** An earlier contract tagged Unsatisfactory: shown as a warning before adding a new contract. */
public record RehireFlag(
        UUID contractId,
        String title,
        String positionName,
        LocalDate startDate,
        LocalDate endDate,
        String reason
) {
}
