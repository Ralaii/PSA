package com.example.psa.dto.request;

import com.example.psa.entity.Branch;
import com.example.psa.entity.JobPosting;
import com.example.psa.entity.Position;
import com.example.psa.enums.JobPostingStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.UUID;

public record CreateJobPostingRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 255) String positionName,
        @NotNull UUID branchId,
        @Size(max = 5000) String requirements,
        @NotNull @Min(1) @Max(100) Integer slots,
        @FutureOrPresent LocalDate startDate,
        @FutureOrPresent LocalDate closesAt,
        @NotNull JobPostingStatus status
) {
    @JsonIgnore
    @AssertTrue(message = "Closing date can't be before the start date")
    public boolean isDateRangeValid() {
        return startDate == null || closesAt == null || !closesAt.isBefore(startDate);
    }

    public JobPosting toEntity(Position position, Branch branch) {
        JobPosting j = new JobPosting();
        j.setTitle(title.trim());
        j.setPosition(position);
        j.setBranch(branch);
        j.setRequirements(requirements == null || requirements.isBlank() ? null : requirements.trim());
        j.setSlots(slots);
        j.setStartsAt(startDate);
        j.setClosesAt(closesAt);
        j.setStatus(status);
        return j;
    }
}