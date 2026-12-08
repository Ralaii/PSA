package com.example.psa.dto.response.project;

import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.entity.ProjectAssignment;

import java.time.LocalDate;
import java.util.UUID;

public record ProjectMemberResponse(
        UUID assignmentId,
        UUID employeeId,
        String projectEmployeeNum,
        String name,
        String projectPosition,
        LocalDate startDate,
        LocalDate endDate
) {
    public static ProjectMemberResponse from(ProjectAssignment a) {
        Employee e = a.getEmployee();
        People p = e.getPeople();
        String name = p.getFirstName() + " " + p.getLastName();
        return new ProjectMemberResponse(
                a.getId(),
                e.getId(),
                a.getProjectEmployeeNum(),
                name,
                a.getProjectPosition(),
                a.getStartDate(),
                a.getEndDate()
        );
    }
}
