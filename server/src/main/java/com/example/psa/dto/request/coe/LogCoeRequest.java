package com.example.psa.dto.request.coe;

import com.example.psa.enums.CoeRequestChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** A COE someone asked for: how, why, when, and the numbers on the printed COE. */
public record LogCoeRequest(
        @NotNull CoeRequestChannel channel,
        @Size(max = 200) String purpose,
        @NotNull @PastOrPresent LocalDate requestedOn,
        @NotBlank @Size(max = 50) String referenceNumber,
        @NotBlank @Size(max = 50) String coeNumber
) {
}
