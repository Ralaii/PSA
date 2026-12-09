package com.example.psa.dto.response.project;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** A survey's members with their contact details, for printing or opening in Excel. */
public record SurveyContactListResponse(
        UUID projectId,
        String projectNumber,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        List<Row> rows
) {
    public record Row(
            UUID employeeId,
            String employeeNumber,
            String lastName,
            String firstName,
            String middleName,
            String suffix,
            String surveyPosition,
            String surveyEmployeeNumber,
            String mobile,
            String telephone,
            String email,
            String address,
            LocalDate startDate,
            LocalDate endDate,
            boolean current
    ) {}
}
