package com.example.psa.dto.request.coe;

import com.example.psa.dto.pdf.CoeRequest;
import com.example.psa.enums.CoeRequestChannel;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * A COE someone asked for: how, why, when, and the numbers on the printed COE. The rest are the same
 * inputs as the preview, so the PDF saved with the entry is the one that was on screen.
 */
public record LogCoeRequest(
        @NotNull CoeRequestChannel channel,
        @Size(max = 200) String purpose,
        @NotNull @PastOrPresent LocalDate requestedOn,
        @NotBlank @Size(max = 50) String referenceNumber,
        @NotBlank @Size(max = 50) String coeNumber,
        LocalDate startDate,
        LocalDate endDate,
        /* left footer logo from Settings; null = the default one */
        UUID footerLogoId,
        @Size(max = 30) String nameInitial
) {
    @JsonIgnore
    @AssertTrue(message = "endDate must not be before startDate")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }

    /** The preview inputs, to build the PDF that is saved with the entry. */
    public CoeRequest toCoeRequest() {
        return new CoeRequest(startDate, endDate, referenceNumber.trim(), coeNumber.trim(), footerLogoId, nameInitial);
    }
}
