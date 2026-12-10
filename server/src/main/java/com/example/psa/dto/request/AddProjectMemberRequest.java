package com.example.psa.dto.request;

import com.example.psa.entity.ProjectAssignment;

import java.time.LocalDate;
import java.util.UUID;

public record AddProjectMemberRequest(
        UUID employeeId,
        String projectEmployeeNum,
        String projectPosition,
        LocalDate startDate,
        LocalDate endDate
) {
    public ProjectAssignment toEntity() {

        ProjectAssignment pa = new ProjectAssignment();
        pa.setProjectEmployeeNum(projectEmployeeNumOrNull());
        pa.setProjectPosition(projectPosition());
        pa.setStartDate(startDate());
        pa.setEndDate(endDate());

        return pa;
    }

    /** The number the project gives this member, trimmed; blank counts as none. */
    public String projectEmployeeNumOrNull() {
        if (projectEmployeeNum == null) return null;
        String trimmed = projectEmployeeNum.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
