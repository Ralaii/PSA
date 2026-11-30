package com.example.psa.dto.request;

import com.example.psa.entity.ProjectAssignment;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EndProjectMemberRequest(
        @NotNull(message = "End date is required")
        LocalDate endDate
) {
    public ProjectAssignment toEntity(LocalDate endDate) {
        ProjectAssignment pa = new ProjectAssignment();
        pa.setEndDate(endDate);
        return pa;
    }
}
