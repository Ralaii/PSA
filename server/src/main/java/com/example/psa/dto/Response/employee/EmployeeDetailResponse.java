package com.example.psa.dto.response.employee;

import com.example.psa.entity.Branch;
import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.EmploymentCategory;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.enums.Gender;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EmployeeDetailResponse(
        UUID id,
        String employeeNumber,
        String name,
        String position,
        String department,
        Branch branch,
        LocalDate birthDate,
        Gender gender,
        CivilStatus civilStatus,
        String pagibigNum,
        String philhealthNum,
        String philsysNum,
        String tinNum,
        String telephoneNum,
        String phoneNum,
        String email,
        LocalDate hireDate,
        EmploymentStatus status,
        EmploymentCategory category,
        LocalDate separatedAt,
        String separationReason,
        List<AddressResponse> addresses,
        List<EducationResponse> education,
        List<EmployeeProjectResponse> projects,
        ServiceLength serviceLength
) {
    public static EmployeeDetailResponse from(Employee e, ServiceLength serviceLength) {
        People p = e.getPeople();

        String name = EmployeeName.format(p.getFirstName(), p.getMiddleName(), p.getLastName());
        return new EmployeeDetailResponse(
                e.getId(),
                e.getEmployeeNumber(),
                name,
                e.getPosition() != null ? e.getPosition().getName() : null,
                e.getDepartment(),
                e.getBranch(),
                p.getBirthDate(),
                p.getGender(),
                p.getCivilStatus(),
                p.getPagibigNum(),
                p.getPhilhealthNum(),
                p.getPhilsysNum(),
                p.getTinNum(),
                p.getTelephoneNum(),
                p.getPhoneNum(),
                p.getEmail(),
                e.getHireDate(),
                e.getStatus(),
                e.getEmploymentCategory(),
                e.getSeparationDate(),
                e.getSeparationReason(),
                p.getAddresses().stream().map(AddressResponse::from).toList(),
                p.getEducation().stream().map(EducationResponse::from).toList(),
                e.getProjectAssignments().stream().map(EmployeeProjectResponse::from).toList(),
                serviceLength);
    }
}