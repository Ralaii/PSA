package com.example.psa.dto.response.employee;


import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.EmploymentStatus;

import java.util.UUID;

public record EmployeeListResponse(
        UUID id,
        String employeeNumber,
        String name,
        String email,
        String position,
        String department,
        String phoneNum,
        EmploymentStatus status
) {
    // used by the JPQL projection
    public EmployeeListResponse(UUID id, String employeeNumber,
                                String firstName, String lastName, String middleName,
                                String email, String position,
                                String department, String phoneNum,
                                EmploymentStatus status) {
        this(id, employeeNumber, EmployeeName.format(firstName, middleName, lastName),
                email, position, department, phoneNum, status);
    }

    public static EmployeeListResponse from(Employee e) {
        People p = e.getPeople();
        return new EmployeeListResponse(
                e.getId(), e.getEmployeeNumber(),
                EmployeeName.format(p.getFirstName(), p.getMiddleName(), p.getLastName()),
                p.getEmail(),
                e.getPosition() != null ? e.getPosition().getName() : null,
                e.getDepartment(),
                p.getPhoneNum(),
                e.getStatus());
    }
}
