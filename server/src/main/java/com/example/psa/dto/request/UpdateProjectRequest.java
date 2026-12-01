package com.example.psa.dto.request;

import com.example.psa.entity.Project;
import com.example.psa.enums.ProjectStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record UpdateProjectRequest(
        @NotNull(message = "Project status is required")
        ProjectStatus status,

        LocalDate startDate,
        LocalDate endDate,
        String description,
        LocalDateTime updatedAt
) {
    public void applyTo(Project project) {
        project.setStatus(status);
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        project.setDescription(description);
        project.setUpdatedAt(LocalDateTime.now());
    }
}
