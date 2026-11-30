package com.example.psa.dto.request;

import com.example.psa.entity.Project;
import com.example.psa.enums.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AddProjectRequest(
        @NotBlank(message = "Project Number is required.")
        String projectNumber,

        @NotBlank(message = "Project Name is required")
        String name,

        String description,

        @NotNull(message = "Start date is required.")
        LocalDate startDate,

        LocalDate endDate,
        ProjectStatus status
) {
        public Project toEntity() {
                Project project = new Project();
                project.setProjectNumber(projectNumber.trim());
                project.setName(name);
                project.setDescription(description);
                project.setStartDate(startDate);
                project.setEndDate(endDate);
                if (status != null) {
                        project.setStatus(status);
                }
                return project;
        }
}
